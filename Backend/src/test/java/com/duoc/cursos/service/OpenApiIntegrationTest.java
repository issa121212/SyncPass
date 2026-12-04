package com.duoc.cursos.service;

import com.duoc.cursos.integration.CognitoProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.openapi.public=true")
@AutoConfigureMockMvc
class OpenApiIntegrationTest {
    @Autowired MockMvc mvc;
    @MockitoBean CognitoProfileService profiles;

    @Test void documentDescribesRealRoutesBearerAndRequestResponseSchemas() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("SyncPass API"))
            .andExpect(jsonPath("$.info.description").value("Proyectos, eventos, inscripciones, recepción QR y encuestas. Cognito autentica; cada operación aplica sus permisos. La recepción web optativa no acredita ubicación física."))
            .andExpect(jsonPath("$.paths['/api/proyectos'].post.responses['400'].description").value("Datos de entrada inválidos"))
            .andExpect(jsonPath("$.paths['/api/proyectos'].post.responses['401'].description").value("Autenticación no aceptada"))
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
            .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
            .andExpect(jsonPath("$.paths['/api/proyectos'].post.requestBody").exists())
            .andExpect(jsonPath("$.paths['/api/eventos/{id}/asistencias/escanear'].post.responses['403']").exists())
            .andExpect(jsonPath("$.paths['/api/eventos/{id}/encuestas/me'].put").exists())
            .andExpect(jsonPath("$.paths['/api/eventos/{id}/asistencias/me'].put.deprecated").value(true))
            .andExpect(jsonPath("$.paths['/api/eventos/{id}/asistencias/me'].put.responses['200']").doesNotExist())
            .andExpect(jsonPath("$.components.schemas.EventoRequest").exists())
            .andExpect(jsonPath("$.components.schemas.EventoResponse").exists())
            .andExpect(jsonPath("$.components.schemas.ErrorResponse").exists())
            .andExpect(jsonPath("$.paths['/api/health'].get.security").isEmpty());
    }

    @Test void publicDocumentationDoesNotOpenBusinessEndpoints() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Swagger UI")));
        mvc.perform(get("/api/eventos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/proyectos")).andExpect(status().isUnauthorized());
    }
}
