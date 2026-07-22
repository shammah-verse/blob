package com.blobai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the full application context against a real PostgreSQL instance to prove
 * that the Flyway migrations apply cleanly and that Hibernate's
 * {@code ddl-auto: validate} agrees with the migrated schema. If any entity
 * mapping drifts from the migrations, context startup fails here rather than in
 * production.
 *
 * <p>The test is skipped automatically on machines without a running Docker
 * daemon ({@code disabledWithoutDocker = true}), so it never breaks a local
 * {@code mvn test}; it runs in CI and on any virtualized environment.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class SchemaValidationIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("blobai")
                    .withUsername("blobai")
                    .withPassword("blobai");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        // Prevent Redis auto-configuration from attempting a real connection
        // during this schema-focused test.
        registry.add("spring.autoconfigure.exclude", () ->
                "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsWithMigratedSchemaAndHibernateValidatePasses() {
        // Reaching this point means Flyway applied all migrations and Hibernate
        // validated every mapping against the resulting schema during startup.
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where success = true", Integer.class);
        assertThat(appliedMigrations).isGreaterThanOrEqualTo(5);
    }

    @Test
    void allRequiredTablesExist() {
        Integer tableCount = jdbcTemplate.queryForObject("""
                select count(*) from information_schema.tables
                where table_schema = 'public'
                  and table_name in (
                    'users', 'organizations', 'organization_members', 'projects',
                    'agents', 'workflows', 'capabilities', 'capability_versions',
                    'capability_usage_history', 'executions'
                  )
                """, Integer.class);
        assertThat(tableCount).isEqualTo(10);
    }

    @Test
    void defaultAgentsAreSeeded() {
        Integer agentCount = jdbcTemplate.queryForObject(
                "select count(*) from agents where deleted_at is null", Integer.class);
        assertThat(agentCount).isGreaterThanOrEqualTo(5);
    }
}
