package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.AsistenciaRequest;
import com.duoc.cursos.model.*;
import com.duoc.cursos.repository.*;
import org.junit.jupiter.api.*;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventoAttendanceTest {
    EventoRepository events;
    AsistenciaRepository attendances;
    InscripcionRepository registrations;
    UsuarioService users;
    ProyectoService projects;
    AsistenciaService service;
    Evento event;
    Usuario receiver;
    Usuario participant;

    @BeforeEach void setup() {
        events = mock(EventoRepository.class); attendances = mock(AsistenciaRepository.class);
        registrations = mock(InscripcionRepository.class); users = mock(UsuarioService.class);
        projects = mock(ProyectoService.class);
        var surveys = mock(EncuestaService.class);
        var queries = new EventoConsultaService(registrations, attendances, surveys, users);
        service = new AsistenciaService(events, registrations, attendances, projects, users,
            new AttendanceLocationPolicy("ENFORCE", "web", "android", "web,android"), queries);
        receiver = user(2L, "VOLUNTARIO"); participant = user(3L, "PARTICIPANTE");
        event = new Evento(); event.setId(7L); event.setEstado(EstadoEvento.PROGRAMADO); event.setCupos(20);
        var project = new Proyecto(); project.setResponsable(user(1L, "DOCENTE")); event.setProyecto(project);
        when(events.findForAttendance(7L)).thenReturn(Optional.of(event));
        when(users.getCurrentUsuario()).thenReturn(receiver);
        when(users.requireById(3L)).thenReturn(participant);
        when(attendances.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    Usuario user(Long id, String role) {
        var u = new Usuario(); u.setId(id); u.setRoles(Set.of(role)); u.setNombre("Nombre Cognito"); return u;
    }
    AsistenciaRequest request(String qr) { return new AsistenciaRequest(qr, true, null, null, null, null, "uuid-1", null); }

    @AfterEach void clearSecurity() { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }

    void webAuthentication() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("synthetic")
            .header("alg", "RS256").subject("receiver").claim("token_use", "access").claim("client_id", "web").build();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(jwt, List.of()));
    }

    @Test void webReceptionPersistsExplicitUnverifiedGeography() {
        webAuthentication(); event.setLatitud(0.0); event.setLongitud(0.0); event.setRadioMetros(200);
        service.escanear(7L, request("ESTUDIANTE_3"));
        verify(attendances).save(argThat(item -> "WEB_NO_VERIFICADA".equals(item.getValidacionGeografica()) &&
            "PRESENCIA_ASUMIDA_POR_RECEPCION".equals(item.getMotivoGeografico()) && item.getLatitud() == null));
    }

    @Test void webClientDoesNotGrantReceptionToParticipant() {
        webAuthentication(); receiver.setRoles(Set.of("PARTICIPANTE"));
        assertEquals(BusinessError.FORBIDDEN, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("ESTUDIANTE_3"))).code());
        verify(attendances, never()).save(any());
    }

    @Test void volunteerCanScanParticipantWithoutOwningProject() {
        var result = service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3"));
        assertTrue(result.esPresente());
        verify(projects, never()).requireOwnerOrAdmin(any());
        verify(registrations).save(any());
    }
    @Test void participantCannotScan() {
        receiver.setRoles(Set.of("PARTICIPANTE"));
        assertEquals(BusinessError.FORBIDDEN, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3"))).code());
        verify(attendances, never()).save(any());
    }
    @Test void ownAttendanceCannotBeWrittenEvenThroughService() {
        assertEquals(BusinessError.FORBIDDEN, assertThrows(BusinessException.class,
            () -> service.actualizarMiAsistencia(7L, request(null))).code());
        verifyNoInteractions(attendances, registrations);
    }
    @Test void qrFromAnotherEventIsRejected() {
        assertEquals(BusinessError.UNPROCESSABLE_ENTITY, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("SYNC_PASS:ASISTENCIA:8:3"))).code());
        verify(attendances, never()).save(any());
    }
    @Test void receiverCannotScanThemself() {
        receiver.setId(3L);
        assertEquals(BusinessError.FORBIDDEN, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3"))).code());
    }
    @Test void cancelledEventDoesNotAcceptAttendance() {
        event.setEstado(EstadoEvento.CANCELADO);
        assertEquals(BusinessError.UNPROCESSABLE_ENTITY, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3"))).code());
    }
    @Test void repeatedScanDoesNotModifyExistingAttendance() {
        var attendance = new Asistencia(); attendance.setEvento(event); attendance.setUsuario(participant);
        attendance.setEsPresente(true);
        when(attendances.findByEventoIdAndUsuarioId(7L, 3L)).thenReturn(Optional.of(attendance));
        assertTrue(service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3")).esPresente());
        verify(attendances, never()).save(any()); verify(registrations, never()).save(any());
    }
    @Test void clientUuidCannotReturnAnotherPersonsAttendance() {
        var attendance = new Asistencia(); attendance.setEvento(event); attendance.setUsuario(user(9L,"PARTICIPANTE"));
        when(attendances.findByClientUuid("uuid-1")).thenReturn(Optional.of(attendance));
        assertEquals(BusinessError.CONFLICT, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3"))).code());
    }
    @Test void scannerTargetMustBeParticipant() {
        participant.setRoles(Set.of("VOLUNTARIO"));
        assertEquals(BusinessError.UNPROCESSABLE_ENTITY, assertThrows(BusinessException.class,
            () -> service.escanear(7L, request("SYNC_PASS:ASISTENCIA:7:3"))).code());
    }
}
