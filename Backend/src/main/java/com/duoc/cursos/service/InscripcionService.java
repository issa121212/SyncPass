package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.EventoResponse;
import com.duoc.cursos.dto.ApiDtos.InscribirseRequest;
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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import java.time.Instant;
import java.util.Optional;

@Service
public class InscripcionService {
    private final EventoRepository eventoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final UsuarioService usuarioService;
    private final EventoConsultaService consultas;

    public InscripcionService(
            EventoRepository eventoRepository,
            InscripcionRepository inscripcionRepository,
            AsistenciaRepository asistenciaRepository,
            UsuarioService usuarioService,
            EventoConsultaService consultas) {
        this.eventoRepository = eventoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.usuarioService = usuarioService;
        this.consultas = consultas;
    }

    @Transactional
    public EventoResponse inscribirse(InscribirseRequest request) {
        Usuario actual = usuarioService.getCurrentUsuario();
        Long eventoId = parseQr(request.codigoQr(), "EVENTO_");
        Evento evento = eventoRepository.findForAttendance(eventoId)
                .orElseThrow(() -> new BusinessException(BusinessError.NOT_FOUND, "Evento no encontrado"));

        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
            throw new BusinessException(BusinessError.UNPROCESSABLE_ENTITY, "El evento está cancelado");
        }

        Optional<Inscripcion> existente = inscripcionRepository.findByEventoIdAndUsuarioId(evento.getId(), actual.getId());
        if (existente.isPresent()) {
            return consultas.detalle(evento, actual);
        }

        validarCupo(evento);
        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setEvento(evento);
        inscripcion.setUsuario(actual);
        inscripcion.setEstado(EstadoInscripcion.INSCRITO);
        inscripcionRepository.save(inscripcion);

        if (asistenciaRepository.findByEventoIdAndUsuarioId(evento.getId(), actual.getId()).isEmpty()) {
            Asistencia asistencia = new Asistencia();
            asistencia.setEvento(evento);
            asistencia.setUsuario(actual);
            asistencia.setEsPresente(false);
            asistencia.setMarcadoEn(Instant.now());
            asistencia.setOrigen(OrigenAsistencia.MANUAL);
            asistenciaRepository.save(asistencia);
        }
        return consultas.detalle(evento, actual);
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
