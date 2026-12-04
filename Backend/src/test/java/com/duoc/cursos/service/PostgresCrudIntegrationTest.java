package com.duoc.cursos.service;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class PostgresCrudIntegrationTest extends ProyectoCrudIntegrationTest {
    @DynamicPropertySource static void postgres(DynamicPropertyRegistry properties) {
        PostgresTestProperties.configure(properties);
    }
}
