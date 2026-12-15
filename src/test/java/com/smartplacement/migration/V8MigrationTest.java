package com.smartplacement.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class V8MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV8AgainstAnInMemoryV7Baseline() {
        String databaseName = "student_email_length_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE students (
                    id BIGINT NOT NULL PRIMARY KEY,
                    email VARCHAR(150) NOT NULL,
                    CONSTRAINT uk_students_email UNIQUE (email)
                )
                """);
        jdbcTemplate.update("INSERT INTO students (id, email) VALUES (1, ?)", "existing@example.com");

        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("7"))
                .target(MigrationVersion.fromVersion("8"))
                .load();
        flyway.migrate();
    }

    @Test
    void widensStudentEmailWithoutLosingExistingDataOrUniqueness() {
        assertEquals("8", flyway.info().current().getVersion().getVersion());
        assertEquals("existing@example.com", jdbcTemplate.queryForObject(
                "SELECT email FROM students WHERE id = 1",
                String.class
        ));
        assertEquals(254, jdbcTemplate.queryForObject("""
                SELECT CHARACTER_MAXIMUM_LENGTH
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_NAME = 'STUDENTS'
                  AND COLUMN_NAME = 'EMAIL'
                """, Integer.class));

        String longEmail = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(25) + ".com";
        jdbcTemplate.update("INSERT INTO students (id, email) VALUES (2, ?)", longEmail);
        assertThrows(DataAccessException.class, () ->
                jdbcTemplate.update("INSERT INTO students (id, email) VALUES (3, ?)", longEmail));
    }
}
