package com.duoc.cursos.service;

import com.duoc.cursos.integration.CognitoProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Validates Flyway and the first authenticated read against disposable PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
class PostgresIdentityIntegrationTest {
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        PostgresTestProperties.configure(registry);
    }
    @Autowired MockMvc mvc;
    @MockitoBean CognitoProfileService profiles;
    @Test void firstAuthenticatedReadProvisionsUserOutsideReadOnlyTransaction() throws Exception {
        mvc.perform(get("/api/eventos").with(jwt().jwt(j -> j
            .issuer("https://cognito-idp.us-east-1.amazonaws.com/us-east-1_test").subject("first-read"))))
            .andExpect(status().isOk());
    }
}
