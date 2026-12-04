package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.EventoRequest;
import com.duoc.cursos.dto.ApiDtos.EventoResponse;
import com.duoc.cursos.dto.ApiDtos.QrResponse;
import com.duoc.cursos.model.Evento;
import com.duoc.cursos.model.Proyecto;
import com.duoc.cursos.model.Usuario;
import com.duoc.cursos.repository.AsistenciaRepository;
import com.duoc.cursos.repository.EventoRepository;
import com.duoc.cursos.repository.InscripcionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import java.util.List;

@Service
public class EventoService {
    private final EventoRepository eventoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final ProyectoService proyectoService;
    private final UsuarioService usuarioService;
    private final CreationIdempotency creations;
    private final PublicCodeAllocator publicCodes;
    private final EventoConsultaService consultas;

    public EventoService(
            EventoRepository eventoRepository,
            InscripcionRepository inscripcionRepository,
            AsistenciaRepository asistenciaRepository,
            ProyectoService proyectoService,
            UsuarioService usuarioService,
            CreationIdempotency creations,
            PublicCodeAllocator publicCodes,
            EventoConsultaService consultas) {
        this.eventoRepository = eventoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.proyectoService = proyectoService;
        this.usuarioService = usuarioService;
        this.creations = creations;
        this.publicCodes = publicCodes;
        this.consultas = consultas;
    }

    @Transactional(readOnly = true)
    public List<EventoResponse> listar(Long proyectoId) {
        List<Evento> eventos = proyectoId == null
                ? eventoRepository.findAllByOrderByFechaHoraAsc()
                : eventoRepository.findByProyectoIdOrderByFechaHoraAsc(proyectoId);
        Usuario actual = usuarioService.getCurrentUsuario();
        return eventos.stream().map(evento -> consultas.detalle(evento, actual)).toList();
    }

    @Transactional(readOnly = true)
    public EventoResponse obtener(Long id) {
        Evento evento = require(id);
        return consultas.detalle(evento, usuarioService.getCurrentUsuario());
    }

    @Transactional
    public EventoResponse crear(EventoRequest request) {
        Usuario actual = usuarioService.getCurrentUsuario();
        String hash = CreationIdempotency.fingerprint(request.proyectoId(), request.nombre(), request.descripcion(),
            request.fechaHora(), request.cupos(), request.recinto(), request.direccion(), request.latitud(),
            request.longitud(), request.radioMetros(), request.estado());
        Long id = creations.resolve(actual.getId(), "EVENTO", request.clientUuid(), hash, () -> {
            Proyecto proyecto = proyectoService.requireParaModificar(request.proyectoId());
            proyectoService.requireOwnerOrAdmin(proyecto);
            Evento evento = new Evento();
            evento.setProyecto(proyecto);
            aplicar(evento, request);
            evento.setCodigoPublico(publicCodes.allocate("EVT"));
            evento = eventoRepository.save(evento);
            evento.setQrContenido("EVENTO_" + evento.getId());
            return eventoRepository.save(evento).getId();
        });
        Evento result = require(id);
        proyectoService.requireOwnerOrAdmin(result.getProyecto());
        return consultas.detalle(result, actual);
    }

    @Transactional
    public EventoResponse actualizar(Long id, EventoRequest request) {
        Evento evento = require(id);
        proyectoService.requireOwnerOrAdmin(evento.getProyecto());

        Proyecto proyecto = proyectoService.requireParaModificar(request.proyectoId());
        proyectoService.requireOwnerOrAdmin(proyecto);
        evento.setProyecto(proyecto);
        aplicar(evento, request);
        return consultas.detalle(eventoRepository.save(evento), usuarioService.getCurrentUsuario());
    }

    @Transactional
    public void eliminar(Long id) {
        Evento initial = require(id);
        proyectoService.requireParaModificar(initial.getProyecto().getId());
        Evento evento = eventoRepository.findForAttendance(id)
            .orElseThrow(() -> new BusinessException(BusinessError.NOT_FOUND, "Evento no encontrado"));
        proyectoService.requireOwnerOrAdmin(evento.getProyecto());
        if (inscripcionRepository.countByEventoId(id) > 0 || asistenciaRepository.countByEventoIdAndEsPresenteTrue(id) > 0)
            throw new BusinessException(BusinessError.CONFLICT, "El evento tiene historial; debe cancelarse, no eliminarse");
        eventoRepository.delete(evento);
    }

    @Transactional(readOnly = true)
    public QrResponse qr(Long id) {
        Evento evento = require(id);
        proyectoService.requireOwnerOrAdmin(evento.getProyecto());
        return new QrResponse(evento.getQrContenido());
    }

    @Transactional(readOnly = true)
    public Evento require(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new BusinessException(BusinessError.NOT_FOUND, "Evento no encontrado"));
    }

    private void aplicar(Evento evento, EventoRequest request) {
        if ((request.latitud() == null) != (request.longitud() == null))
            throw new BusinessException(BusinessError.UNPROCESSABLE_ENTITY, "Completa latitud y longitud juntas");
        if (evento.getId() != null && request.cupos() != null && request.cupos() > 0 &&
                request.cupos() < inscripcionRepository.countByEventoId(evento.getId()))
            throw new BusinessException(BusinessError.CONFLICT, "El cupo no puede ser menor que las inscripciones existentes");
        evento.setNombre(request.nombre().trim());
        evento.setDescripcion(request.descripcion());
        evento.setFechaHora(request.fechaHora());
        evento.setCupos(request.cupos() == null ? 0 : request.cupos());
        evento.setRecinto(request.recinto());
        evento.setDireccion(request.direccion());
        evento.setLatitud(request.latitud());
        evento.setLongitud(request.longitud());
        evento.setRadioMetros(request.radioMetros() == null ? 200 : request.radioMetros());
        if (request.estado() != null) {
            evento.setEstado(request.estado());
        }
    }

}
