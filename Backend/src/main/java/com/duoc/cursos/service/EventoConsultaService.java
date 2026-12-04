package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.AsistenciaResponse;
import com.duoc.cursos.dto.ApiDtos.AsistenteResponse;
import com.duoc.cursos.dto.ApiDtos.EncuestaResponse;
import com.duoc.cursos.dto.ApiDtos.EventoResponse;
import com.duoc.cursos.dto.ApiDtos.UsuarioResumen;
import com.duoc.cursos.model.Asistencia;
import com.duoc.cursos.model.Evento;
import com.duoc.cursos.model.Usuario;
import com.duoc.cursos.repository.AsistenciaRepository;
import com.duoc.cursos.repository.InscripcionRepository;
import com.duoc.cursos.mapper.AsistenciaMapper;
import com.duoc.cursos.mapper.EventoMapper;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.List;

@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class EventoConsultaService {
    private final InscripcionRepository inscripcionRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final EncuestaService encuestaService;
    private final UsuarioService usuarioService;

    public EventoConsultaService(
            InscripcionRepository inscripcionRepository,
            AsistenciaRepository asistenciaRepository,
            EncuestaService encuestaService,
            UsuarioService usuarioService) {
        this.inscripcionRepository = inscripcionRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.encuestaService = encuestaService;
        this.usuarioService = usuarioService;
    }

    public EventoResponse detalle(Evento evento, Usuario actual) {
        long inscritos = inscripcionRepository.countByEventoId(evento.getId());
        long presentes = asistenciaRepository.countByEventoIdAndEsPresenteTrue(evento.getId());

        boolean inscrito = false;
        boolean esPresente = false;
        boolean encuestaRespondida = false;
        if (actual != null) {
            inscrito = inscripcionRepository.existsByEventoIdAndUsuarioId(evento.getId(), actual.getId());
            Optional<Asistencia> asistencia = asistenciaRepository.findByEventoIdAndUsuarioId(evento.getId(), actual.getId());
            esPresente = asistencia.map(Asistencia::isEsPresente).orElse(false);
            encuestaRespondida = asistencia
                    .flatMap(a -> encuestaService.buscarPorAsistencia(a.getId()))
                    .isPresent();
        }

        return EventoMapper.toResponse(evento, inscritos, presentes, inscrito, esPresente, encuestaRespondida);
    }

    public AsistenciaResponse asistencia(Asistencia asistencia) {
        Usuario estudiante = asistencia.getUsuario();
        EncuestaResponse encuesta = encuestaService.buscarPorAsistencia(asistencia.getId()).orElse(null);
        return AsistenciaMapper.toResponse(asistencia,
                new UsuarioResumen(estudiante.getId(), usuarioService.nombreVisible(estudiante), usuarioService.emailVisible(estudiante)), encuesta);
    }


    public List<AsistenteResponse> asistentes(Long eventoId) {
        return inscripcionRepository.findByEventoIdOrderByCreadoEnAsc(eventoId).stream()
                .map(inscripcion -> {
                    Usuario estudiante = inscripcion.getUsuario();
                    Optional<Asistencia> asistencia = asistenciaRepository.findByEventoIdAndUsuarioId(eventoId, estudiante.getId());
                    EncuestaResponse encuesta = asistencia
                            .flatMap(a -> encuestaService.buscarPorAsistencia(a.getId()))
                            .orElse(null);
                    return new AsistenteResponse(
                            estudiante.getId(),
                            usuarioService.nombreVisible(estudiante),
                            usuarioService.emailVisible(estudiante),
                            true,
                            asistencia.map(Asistencia::isEsPresente).orElse(false),
                            asistencia.map(Asistencia::getMarcadoEn).orElse(null),
                            encuesta
                    );
                })
                .toList();
    }
}
