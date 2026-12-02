package com.duoc.cursos.service;

import com.duoc.cursos.domain.*;
import com.duoc.cursos.dto.ApiDtos.InscribirseRequest;
import com.duoc.cursos.model.*;
import com.duoc.cursos.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InscripcionServiceTest {
    final EventoRepository eventos = mock(EventoRepository.class);
    final InscripcionRepository inscripciones = mock(InscripcionRepository.class);
    final AsistenciaRepository asistencias = mock(AsistenciaRepository.class);
    final UsuarioService usuarios = mock(UsuarioService.class);
    final EventoConsultaService consultas = mock(EventoConsultaService.class);
    final InscripcionService service = new InscripcionService(eventos, inscripciones, asistencias, usuarios, consultas);
    Evento evento;
    Usuario usuario;

    @BeforeEach void preparar() {
        evento = new Evento(); evento.setId(7L); evento.setCupos(2);
        usuario = new Usuario(); usuario.setId(3L);
        when(usuarios.getCurrentUsuario()).thenReturn(usuario);
        when(eventos.findForAttendance(7L)).thenReturn(Optional.of(evento));
    }

    @Test void inscribirNoConfirmaPresencia() {
        service.inscribirse(new InscribirseRequest("EVENTO_7"));
        var captura = ArgumentCaptor.forClass(Asistencia.class);
        verify(asistencias).save(captura.capture());
        assertFalse(captura.getValue().isEsPresente());
        assertSame(usuario, captura.getValue().getUsuario());
        assertSame(evento, captura.getValue().getEvento());
        verify(inscripciones).save(argThat(i -> i.getEstado() == EstadoInscripcion.INSCRITO));
    }

    @Test void reintentoNoDuplicaInscripcionNiAsistencia() {
        when(inscripciones.findByEventoIdAndUsuarioId(7L, 3L)).thenReturn(Optional.of(new Inscripcion()));
        service.inscribirse(new InscribirseRequest("EVENTO_7"));
        verify(inscripciones, never()).save(any());
        verifyNoInteractions(asistencias);
        verify(consultas).detalle(evento, usuario);
    }

    @Test void cupoAgotadoRechazaSinEscrituras() {
        when(inscripciones.countByEventoId(7L)).thenReturn(2L);
        assertEquals(BusinessError.UNPROCESSABLE_ENTITY, assertThrows(BusinessException.class,
            () -> service.inscribirse(new InscribirseRequest("EVENTO_7"))).code());
        verify(inscripciones, never()).save(any());
        verifyNoInteractions(asistencias);
    }
}
