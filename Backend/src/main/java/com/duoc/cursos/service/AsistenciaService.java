package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.AsistenciaRequest;
import com.duoc.cursos.dto.ApiDtos.AsistenciaResponse;
import com.duoc.cursos.dto.ApiDtos.AsistenteResponse;
import com.duoc.cursos.model.Asistencia;
import com.duoc.cursos.model.EstadoEvento;
import com.duoc.cursos.model.EstadoInscripcion;
import com.duoc.cursos.model.Evento;
import com.duoc.cursos.model.Inscripcion;
import com.duoc.cursos.model.OrigenAsistencia;
import com.duoc.cursos.model.Usuario;
import com.duoc.cursos.repository.AsistenciaRepository;
import com.duoc.cursos.repository.EventoRepository;
import com.duoc.cursos.repository.InscripcionRepository;
import com.duoc.cursos.security.CognitoRoles;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import java.time.Instant;
import java.util.List;

@Service
public class AsistenciaService {
    private final EventoRepository eventoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final ProyectoService proyectoService;
    private final UsuarioService usuarioService;
    private final AttendanceLocationPolicy locationPolicy;
    private final EventoConsultaService consultas;

    public AsistenciaService(
            EventoRepository eventoRepository,
            InscripcionRepository inscripcionRepository,
            AsistenciaRepository asistenciaRepository,
            ProyectoService proyectoService,
            UsuarioService usuarioService,
            AttendanceLocationPolicy locationPolicy,
            EventoConsultaService consultas) {
        this.eventoRepository = eventoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.proyectoService = proyectoService;
        this.usuarioService = usuarioService;
        this.locationPolicy = locationPolicy;
        this.consultas = consultas;
    }

    @Transactional(readOnly = true)
    public List<AsistenteResponse> asistentes(Long eventoId) {
        Evento evento = require(eventoId);
        requireScanner(evento);

        return consultas.asistentes(eventoId);
    }

    @Transactional
    public AsistenciaResponse escanear(Long eventoId, AsistenciaRequest request) {
        Evento evento = eventoRepository.findForAttendance(eventoId)
                .orElseThrow(() -> new BusinessException(BusinessError.NOT_FOUND, "Evento no encontrado"));
        Usuario receptor = requireScanner(evento);
        Long estudianteId = participanteDelQr(eventoId, request.codigoQr());
        Usuario estudiante = usuarioService.requireById(estudianteId);
        if (!estudiante.getRoles().contains(CognitoRoles.PARTICIPANTE))
            throw new BusinessException(BusinessError.UNPROCESSABLE_ENTITY, "El QR debe pertenecer a un participante");
        if (receptor.getId().equals(estudianteId))
            throw new BusinessException(BusinessError.FORBIDDEN, "No puedes registrar tu propia asistencia");
        if (request.clientUuid() != null && !request.clientUuid().isBlank()) {
            var previous = asistenciaRepository.findByClientUuid(request.clientUuid());
            if (previous.isPresent()) {
                var attendance = previous.get();
                if (!attendance.getEvento().getId().equals(eventoId) ||
                        !attendance.getUsuario().getId().equals(estudianteId))
                    throw new BusinessException(BusinessError.CONFLICT, "La operacion corresponde a otro registro");
                return consultas.asistencia(attendance);
            }
        }
        var existing = asistenciaRepository.findByEventoIdAndUsuarioId(eventoId, estudianteId);
        if (existing.isPresent() && existing.get().isEsPresente())
            return consultas.asistencia(existing.get());
        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO)
            throw new BusinessException(BusinessError.UNPROCESSABLE_ENTITY, "El evento no admite nuevas asistencias");

        var geographicDecision = locationPolicy.validate(evento, request, Instant.now());

        Inscripcion inscripcion = inscripcionRepository.findByEventoIdAndUsuarioId(eventoId, estudianteId)
                .orElse(null);
        if (inscripcion == null) {
            validarCupo(evento);
            inscripcion = new Inscripcion();
            inscripcion.setEvento(evento);
            inscripcion.setUsuario(estudiante);
        }
        inscripcion.setEstado(EstadoInscripcion.ASISTIO);
        inscripcionRepository.save(inscripcion);

        Asistencia asistencia = asistenciaRepository.findByEventoIdAndUsuarioId(eventoId, estudianteId)
                .orElseGet(Asistencia::new);
        asistencia.setEvento(evento);
        asistencia.setUsuario(estudiante);
        asistencia.setEsPresente(true);
        asistencia.setMarcadoEn(request.marcadoEn() == null ? Instant.now() : request.marcadoEn());
        asistencia.setLatitud(request.latitud());
        asistencia.setLongitud(request.longitud());
        asistencia.setPrecisionMetros(request.precisionMetros());
        asistencia.setUbicacionEn(request.ubicacionEn());
        asistencia.setValidacionGeografica(geographicDecision.status());
        asistencia.setMotivoGeografico(geographicDecision.reason());
        asistencia.setOrigen(OrigenAsistencia.QR);
        if (request.clientUuid() != null && !request.clientUuid().isBlank()) {
            asistencia.setClientUuid(request.clientUuid());
        }
        return consultas.asistencia(asistenciaRepository.save(asistencia));
    }

    @Transactional(readOnly = true)
    public AsistenciaResponse miAsistencia(Long eventoId) {
        Usuario actual = usuarioService.getCurrentUsuario();
        require(eventoId);
        Asistencia asistencia = asistenciaRepository.findByEventoIdAndUsuarioId(eventoId, actual.getId())
                .orElseThrow(() -> new BusinessException(BusinessError.NOT_FOUND, "No tienes asistencia registrada para este evento"));
        return consultas.asistencia(asistencia);
    }

    @Transactional
    public AsistenciaResponse actualizarMiAsistencia(Long eventoId, AsistenciaRequest request) {
        throw new BusinessException(BusinessError.FORBIDDEN,
                "La asistencia solo se confirma mediante el escaneo de un receptor autorizado");
    }

    @Transactional(readOnly = true)
    public Evento require(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new BusinessException(BusinessError.NOT_FOUND, "Evento no encontrado"));
    }

    private Usuario requireScanner(Evento evento) {
        Usuario actual = usuarioService.getCurrentUsuario();
        if (actual.getRoles().contains(CognitoRoles.ADMIN) ||
                actual.getRoles().contains(CognitoRoles.VOLUNTARIO) ||
                actual.getRoles().contains(CognitoRoles.ESTUDIANTE)) return actual;
        if (actual.getRoles().contains(CognitoRoles.DOCENTE)) {
            proyectoService.requireOwnerOrAdmin(evento.getProyecto());
            return actual;
        }
        throw new BusinessException(BusinessError.FORBIDDEN, "Solo recepcion o el docente responsable pueden escanear");
    }

    private Long participanteDelQr(Long eventoId, String qr) {
        if (qr != null && qr.startsWith("SYNC_PASS:ASISTENCIA:")) {
            String[] partes = qr.split(":");
            if (partes.length != 4) throw new BusinessException(BusinessError.BAD_REQUEST, "QR invalido");
            try {
                if (!eventoId.equals(Long.valueOf(partes[2])))
                    throw new BusinessException(BusinessError.UNPROCESSABLE_ENTITY, "El QR corresponde a otro evento");
                return Long.valueOf(partes[3]);
            } catch (NumberFormatException ex) {
                throw new BusinessException(BusinessError.BAD_REQUEST, "QR invalido");
            }
        }
        return parseQr(qr, "ESTUDIANTE_"); // Existing personal credentials remain readable.
    }

    private void validarCupo(Evento evento) {
        if (evento.getCupos() != null && evento.getCupos() > 0
                && inscripcionRepository.countByEventoId(evento.getId()) >= evento.getCupos()) {
            throw new BusinessException(BusinessError.UNPROCESSABLE_ENTITY, "El evento no tiene cupos disponibles");
        }
    }

    private Long parseQr(String contenido, String prefijo) {
        if (contenido == null || !contenido.startsWith(prefijo)) {
            throw new BusinessException(BusinessError.BAD_REQUEST, "Código QR inválido. Se esperaba " + prefijo + "{id}");
        }
        try {
            return Long.parseLong(contenido.substring(prefijo.length()).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(BusinessError.BAD_REQUEST, "El ID del código QR no es numérico");
        }
    }

}
