package com.duoc.cursos.service;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;

/** Disposable database shared by PostgreSQL tests in this JVM. Never reads .env or TEST_POSTGRES_URL. */
final class PostgresTestProperties {
    private PostgresTestProperties() {}
    private static final class Database {
        static final PostgreSQLContainer<?> INSTANCE = start();
        private static PostgreSQLContainer<?> start() {
            var database = new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("syncpass_test");
            database.start();
            Runtime.getRuntime().addShutdownHook(new Thread(database::stop, "stop-test-postgres"));
            return database;
        }
    }
    static void configure(DynamicPropertyRegistry properties) {
        var database = Database.INSTANCE;
        properties.add("spring.datasource.url", database::getJdbcUrl);
        properties.add("spring.datasource.username", database::getUsername);
        properties.add("spring.datasource.password", database::getPassword);
        properties.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        properties.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
        properties.add("spring.flyway.enabled", () -> true);
    }
}
