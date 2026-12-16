package com.smartplacement.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class V12MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV12AgainstAnInMemoryV11Baseline() {
        String databaseName = "student_target_role_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE students (
                    id BIGINT NOT NULL PRIMARY KEY,
                    full_name VARCHAR(100) NOT NULL,
                    email VARCHAR(254) NOT NULL
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE student_learning_progress (
                    id BIGINT NOT NULL PRIMARY KEY,
                    student_id BIGINT NOT NULL,
                    normalized_skill_name VARCHAR(80) NOT NULL,
                    progress_status VARCHAR(20) NOT NULL
                )
                """);
        jdbcTemplate.update("INSERT INTO students (id, full_name, email) VALUES (1, ?, ?)",
                "Existing Student", "existing@example.com");
        jdbcTemplate.update("""
                INSERT INTO student_learning_progress
                    (id, student_id, normalized_skill_name, progress_status)
                VALUES (1, 1, 'python', 'IN_PROGRESS')
                """);

        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("11"))
                .target(MigrationVersion.fromVersion("12"))
                .load();
        flyway.migrate();
    }

    @Test
    void addsNullableTargetRoleWithoutChangingExistingStudentOrProgressData() {
        assertEquals("12", flyway.info().current().getVersion().getVersion());
        assertNull(jdbcTemplate.queryForObject(
                "SELECT target_role FROM students WHERE id = 1", String.class));
        assertEquals("Existing Student", jdbcTemplate.queryForObject(
                "SELECT full_name FROM students WHERE id = 1", String.class));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_learning_progress", Integer.class));
        assertEquals("IN_PROGRESS", jdbcTemplate.queryForObject(
                "SELECT progress_status FROM student_learning_progress WHERE id = 1", String.class));
        assertEquals(50, jdbcTemplate.queryForObject("""
                SELECT CHARACTER_MAXIMUM_LENGTH
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_NAME = 'STUDENTS'
                  AND COLUMN_NAME = 'TARGET_ROLE'
                """, Integer.class));

        jdbcTemplate.update("UPDATE students SET target_role = ? WHERE id = 1", "Java Backend Developer");
        assertEquals("Java Backend Developer", jdbcTemplate.queryForObject(
                "SELECT target_role FROM students WHERE id = 1", String.class));
    }
}
