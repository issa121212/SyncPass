package com.duoc.cursos.service;

import com.duoc.cursos.integration.CognitoProfileService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.MediaType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** HTTP/servicios/H2 con JWT sintéticos; no simula verificación criptográfica de Cognito. */
@SpringBootTest(properties = {
    "app.attendance.geo-mode=ENFORCE",
    "app.attendance.web-client-ids=web-test",
    "aws.cognito.client-id=android-test",
    "aws.cognito.allowed-client-ids=android-test,web-test"
})
@AutoConfigureMockMvc
class WebReceptionIntegrationTest {
    @Autowired MockMvc mvc;
    @MockitoBean CognitoProfileService profiles;
    long eventId;
    long participantId;
    String run;

    RequestPostProcessor account(String identity, String client, String role) {
        return jwt().jwt(j -> j.issuer("https://cognito-idp.us-east-1.amazonaws.com/us-east-1_test")
            .subject(run + identity).claim("token_use", "access").claim("client_id", client)
            .claim("cognito:groups", List.of(role)))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    long id(String json) {
        var matcher = java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(json);
        if (!matcher.find()) throw new AssertionError(json);
        return Long.parseLong(matcher.group(1));
    }

    @BeforeEach void fixture() throws Exception {
        run = UUID.randomUUID().toString();
        when(profiles.profile(any())).thenAnswer(inv -> {
            Jwt token = inv.getArgument(0);
            return new CognitoProfileService.Profile("QA", token.getSubject() + "@example.com");
        });
        var teacher = account("teacher", "android-test", "DOCENTE");
        long project = id(mvc.perform(post("/api/proyectos").with(teacher).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nombre\":\"QA canal web\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        eventId = id(mvc.perform(post("/api/eventos").with(teacher).contentType(MediaType.APPLICATION_JSON)
            .content("{\"proyectoId\":" + project + ",\"nombre\":\"Zona QA\",\"fechaHora\":\"2026-12-04T14:00:00\",\"cupos\":5,\"latitud\":0,\"longitud\":0,\"radioMetros\":200}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        participantId = id(mvc.perform(get("/api/auth/me").with(account("participant", "web-test", "PARTICIPANTE")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    String capture(String uuid) {
        return "{\"codigoQr\":\"ESTUDIANTE_" + participantId + "\",\"clientUuid\":\"" + uuid + "\"}";
    }

    @Test void webRegistersWithoutCoordinatesAndRetryDoesNotDuplicate() throws Exception {
        var receiver = account("receiver", "web-test", "VOLUNTARIO");
        String body = capture(UUID.randomUUID().toString());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post("/api/eventos/" + eventId + "/asistencias/escanear").with(receiver)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.esPresente").value(true));
        }
        mvc.perform(get("/api/eventos/" + eventId).with(receiver)).andExpect(status().isOk())
            .andExpect(jsonPath("$.inscritos").value(1)).andExpect(jsonPath("$.presentes").value(1));
    }

    @Test void androidMissingOrOutsideLocationIsStillRejectedWithoutWritingAttendance() throws Exception {
        var receiver = account("receiver", "android-test", "VOLUNTARIO");
        mvc.perform(post("/api/eventos/" + eventId + "/asistencias/escanear").with(receiver)
            .contentType(MediaType.APPLICATION_JSON).content(capture(UUID.randomUUID().toString())))
            .andExpect(status().isUnprocessableEntity());
        String time = Instant.now().toString();
        String outside = capture(UUID.randomUUID().toString()).replace("}",
            ",\"latitud\":1,\"longitud\":1,\"precisionMetros\":10,\"marcadoEn\":\"" + time + "\",\"ubicacionEn\":\"" + time + "\"}");
        mvc.perform(post("/api/eventos/" + eventId + "/asistencias/escanear").with(receiver)
            .contentType(MediaType.APPLICATION_JSON).content(outside)).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/eventos/" + eventId).with(receiver)).andExpect(status().isOk())
            .andExpect(jsonPath("$.inscritos").value(0)).andExpect(jsonPath("$.presentes").value(0));
    }

    @Test void webClientDoesNotGrantParticipantPermissionToScan() throws Exception {
        mvc.perform(post("/api/eventos/" + eventId + "/asistencias/escanear")
            .with(account("participant", "web-test", "PARTICIPANTE"))
            .contentType(MediaType.APPLICATION_JSON).content(capture(UUID.randomUUID().toString())))
            .andExpect(status().isForbidden());
    }
}
