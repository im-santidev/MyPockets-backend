package io.github.imsantidev.mypockets.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Temporary PostgreSQL that is created for the tests and removed when they end, so they never use the
 * database of the developer. It only needs Docker running.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabase {

    /**
     * Static, so every test context shares the same container instead of starting its own.
     */
    private static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer("postgres:18");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return CONTAINER;
    }
}
