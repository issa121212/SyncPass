package com.duoc.cursos.service;

import com.duoc.cursos.integration.CognitoProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PostgresBusinessFlowIntegrationTest {
    @DynamicPropertySource static void database(DynamicPropertyRegistry properties) {
        PostgresTestProperties.configure(properties);
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate sql;
    @MockitoBean CognitoProfileService profiles;

    @BeforeEach void attributes() {
        when(profiles.profile(any())).thenAnswer(invocation -> {
            Jwt token = invocation.getArgument(0);
            return new CognitoProfileService.Profile("Persona " + token.getSubject(), token.getSubject() + "@example.com");
        });
    }
    private RequestPostProcessor account(String subject, String role) {
        return jwt().jwt(j -> j.issuer("https://cognito-idp.us-east-1.amazonaws.com/us-east-1_test")
            .subject(subject).claim("cognito:groups", List.of(role)))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
    private long id(String body) {
        var matcher = java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(body);
        assertTrue(matcher.find(), body);
        return Long.parseLong(matcher.group(1));
    }
    private long project(String owner) throws Exception {
        return id(mvc.perform(post("/api/proyectos").with(account(owner, "DOCENTE"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Proyecto de prueba\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
    private String eventBody(long project, int capacity, String state) {
        return """
            {"proyectoId":%d,"nombre":"Taller de prueba","fechaHora":"2026-12-10T10:30:45",
             "cupos":%d,"estado":"%s"}
            """.formatted(project, capacity, state);
    }
    private long event(String owner, long project) throws Exception {
        return id(mvc.perform(post("/api/eventos").with(account(owner, "DOCENTE"))
            .contentType(MediaType.APPLICATION_JSON).content(eventBody(project, 3, "PROGRAMADO")))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
    private void register(long event, String subject) throws Exception {
        mvc.perform(post("/api/eventos/inscribirse").with(account(subject, "PARTICIPANTE"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"codigoQr\":\"EVENTO_" + event + "\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.esPresente").value(false));
    }

    @Test void eventLifecyclePreservesHistoryCapacityAndOwnership() throws Exception {
        long project = project("event-owner"); long event = event("event-owner", project);
        register(event, "capacity-one"); register(event, "capacity-two");
        mvc.perform(put("/api/eventos/" + event).with(account("event-owner", "DOCENTE"))
            .contentType(MediaType.APPLICATION_JSON).content(eventBody(project, 1, "PROGRAMADO")))
            .andExpect(status().isConflict());
        mvc.perform(put("/api/eventos/" + event).with(account("foreign-owner", "DOCENTE"))
            .contentType(MediaType.APPLICATION_JSON).content(eventBody(project, 3, "CANCELADO")))
            .andExpect(status().isForbidden());
        mvc.perform(put("/api/eventos/" + event).with(account("event-owner", "DOCENTE"))
            .contentType(MediaType.APPLICATION_JSON).content(eventBody(project, 3, "CANCELADO")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"))
            .andExpect(jsonPath("$.inscritos").value(2));
        mvc.perform(delete("/api/eventos/" + event).with(account("event-owner", "DOCENTE")))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/eventos/" + event).with(account("capacity-one", "PARTICIPANTE")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.inscrito").value(true))
            .andExpect(jsonPath("$.esPresente").value(false));
        long empty = event("event-owner", project);
        mvc.perform(delete("/api/eventos/" + empty).with(account("event-owner", "DOCENTE")))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/eventos/" + empty).with(account("event-owner", "DOCENTE")))
            .andExpect(status().isNotFound());
    }

    @Test void surveyRequiresPresenceUpdatesOneRowAndProtectsConsultation() throws Exception {
        long event = event("survey-owner", project("survey-owner"));
        var participant = account("survey-participant", "PARTICIPANTE");
        String path = "/api/eventos/" + event + "/encuestas/me";
        String answer = "{\"satisfaccion\":4,\"utilidad\":5,\"comentarios\":\"Primera\"}";
        mvc.perform(put(path).with(participant).contentType(MediaType.APPLICATION_JSON).content(answer))
            .andExpect(status().isNotFound());
        register(event, "survey-participant");
        mvc.perform(put(path).with(participant).contentType(MediaType.APPLICATION_JSON).content(answer))
            .andExpect(status().is(422));
        long person = id(mvc.perform(get("/api/auth/me").with(participant)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
        mvc.perform(post("/api/eventos/" + event + "/asistencias/escanear").with(account("survey-reception", "VOLUNTARIO"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"codigoQr\":\"ESTUDIANTE_" + person + "\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.esPresente").value(true));
        mvc.perform(put(path).with(participant).contentType(MediaType.APPLICATION_JSON)
            .content("{\"satisfaccion\":0,\"utilidad\":6}"))
            .andExpect(status().isBadRequest());
        long survey = id(mvc.perform(put(path).with(participant).contentType(MediaType.APPLICATION_JSON).content(answer))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        mvc.perform(put(path).with(participant).contentType(MediaType.APPLICATION_JSON)
            .content("{\"satisfaccion\":5,\"utilidad\":3,\"comentarios\":\"Actualizada\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(survey));
        mvc.perform(get("/api/eventos/" + event + "/asistencias/me").with(participant))
            .andExpect(status().isOk()).andExpect(jsonPath("$.encuesta.comentarios").value("Actualizada"));
        String consultation = "/api/eventos/" + event + "/encuestas";
        mvc.perform(get(consultation).with(participant)).andExpect(status().isForbidden());
        mvc.perform(get(consultation).with(account("foreign-survey-owner", "DOCENTE"))).andExpect(status().isForbidden());
        mvc.perform(get(consultation).with(account("survey-owner", "DOCENTE")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].satisfaccion").value(5));
        mvc.perform(get(consultation).with(account("survey-admin", "ADMIN"))).andExpect(status().isOk());
        assertEquals(1, sql.queryForObject("select count(*) from encuestas where id = ?", Integer.class, survey));
    }

    @Test void concurrentCreationIsIdempotentAndUuidIsScopedToTheActor() throws Exception {
        String owner = "concurrent-owner";
        mvc.perform(get("/api/auth/me").with(account(owner, "DOCENTE"))).andExpect(status().isOk());
        String uuid = UUID.randomUUID().toString();
        String body = "{\"nombre\":\"Concurrente\",\"clientUuid\":\"" + uuid + "\"}";
        java.util.concurrent.Callable<Long> create = () -> id(mvc.perform(post("/api/proyectos")
            .with(account(owner, "DOCENTE")).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long resource;
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(create); var second = pool.submit(create);
            resource = first.get(15, TimeUnit.SECONDS);
            assertEquals(resource, second.get(15, TimeUnit.SECONDS));
        }
        assertEquals(1, sql.queryForObject("select count(*) from creaciones_operaciones where client_uuid = ?", Integer.class, uuid));
        mvc.perform(post("/api/proyectos").with(account(owner, "DOCENTE")).contentType(MediaType.APPLICATION_JSON)
            .content(body.replace("Concurrente", "Otro contenido"))).andExpect(status().isConflict());
        long another = id(mvc.perform(post("/api/proyectos").with(account("independent-owner", "DOCENTE"))
            .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString());
        assertNotEquals(resource, another);
        mvc.perform(post("/api/proyectos").with(account(owner, "DOCENTE")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nombre\":\"Inválido\",\"clientUuid\":\"not-a-uuid\"}"))
            .andExpect(status().is(422));
    }
}
