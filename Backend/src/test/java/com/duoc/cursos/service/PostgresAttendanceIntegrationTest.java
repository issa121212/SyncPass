package com.duoc.cursos.service;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class PostgresAttendanceIntegrationTest extends AttendanceFlowIntegrationTest {
    @DynamicPropertySource static void postgres(DynamicPropertyRegistry properties) {
        PostgresTestProperties.configure(properties);
    }
}
