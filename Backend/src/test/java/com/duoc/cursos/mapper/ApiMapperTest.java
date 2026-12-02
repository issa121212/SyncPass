package com.duoc.cursos.mapper;

import com.duoc.cursos.dto.ApiDtos.UsuarioResumen;
import com.duoc.cursos.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class ApiMapperTest {
    @Test void eventoConservaIdentidadFechaYSeparaInscripcionDePresencia() {
        var proyecto = new Proyecto(); proyecto.setId(7L); proyecto.setNombre("Proyecto repetido");
        var evento = new Evento(); evento.setId(11L); evento.setProyecto(proyecto);
        evento.setCodigoPublico("EV-ABC123"); evento.setNombre("Taller");
        evento.setFechaHora(LocalDateTime.of(2026, 12, 5, 10, 30, 45));
        var response = EventoMapper.toResponse(evento, 9, 3, true, false, false);
        assertAll(
            () -> assertEquals(11L, response.id()),
            () -> assertEquals(7L, response.proyectoId()),
            () -> assertEquals("EV-ABC123", response.codigoPublico()),
            () -> assertEquals(evento.getFechaHora(), response.fechaHora()),
            () -> assertEquals(9, response.inscritos()),
            () -> assertEquals(3, response.presentes()),
            () -> assertTrue(response.inscrito()),
            () -> assertFalse(response.esPresente()),
            () -> assertFalse(response.encuestaRespondida())
        );
    }

    @Test void proyectoAdmiteResponsableAusenteSinInventarDatos() {
        var proyecto = new Proyecto(); proyecto.setId(7L); proyecto.setCodigoPublico("PR-ABC123");
        var response = ProyectoMapper.toResponse(proyecto, null);
        assertEquals("PR-ABC123", response.codigoPublico());
        assertNull(response.responsable());
    }

    @Test void asistenciaConservaPersonaYCoordenadasSinConvertirPendienteEnPresente() {
        var evento = new Evento(); evento.setId(11L);
        var asistencia = new Asistencia(); asistencia.setEvento(evento); asistencia.setId(20L);
        asistencia.setEsPresente(false); asistencia.setLatitud(-33.45); asistencia.setLongitud(-70.66);
        asistencia.setPrecisionMetros(15.0);
        var persona = new UsuarioResumen(3L, "Participante", "p@example.com");
        var response = AsistenciaMapper.toResponse(asistencia, persona, null);
        assertAll(
            () -> assertEquals(11L, response.eventoId()),
            () -> assertSame(persona, response.estudiante()),
            () -> assertFalse(response.esPresente()),
            () -> assertEquals(-33.45, response.latitud()),
            () -> assertEquals(-70.66, response.longitud()),
            () -> assertEquals(15.0, response.precisionMetros()),
            () -> assertNull(response.encuesta())
        );
    }
}
