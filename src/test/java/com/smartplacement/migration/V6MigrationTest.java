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

class V6MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV6AgainstAnInMemoryV5Baseline() {
        String databaseName = "student_performance_history_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE users (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE students (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE applications (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY
                )
                """);

        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("5"))
                .target(MigrationVersion.fromVersion("6"))
                .load();
        flyway.migrate();
    }

    @Test
    void appliesV6WithoutCreatingHistoricalEventsAndAddsTimelineIndexes() {
        assertEquals("6", flyway.info().current().getVersion().getVersion());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM application_status_history",
                Integer.class
        ));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_learning_progress_history",
                Integer.class
        ));

        assertIndexExists("IDX_APPLICATION_STATUS_HISTORY_APPLICATION_CHANGED_AT");
        assertIndexExists("IDX_STUDENT_LEARNING_PROGRESS_HISTORY_STUDENT_CHANGED_AT");
        assertIndexExists("IDX_STUDENT_LEARNING_PROGRESS_HISTORY_STUDENT_SKILL_CHANGED_AT");
    }

    @Test
    void historyForeignKeysAndStatusChecksRejectInvalidRowsAndPreventCascadingDeletes() {
        jdbcTemplate.update("INSERT INTO users (id) VALUES (1)");
        jdbcTemplate.update("INSERT INTO students (id) VALUES (1)");
        jdbcTemplate.update("INSERT INTO applications (id) VALUES (1)");

        jdbcTemplate.update("""
                INSERT INTO application_status_history
                    (application_id, from_status, to_status, actor_user_id)
                VALUES (1, NULL, 'PENDING', 1)
                """);
        jdbcTemplate.update("""
                INSERT INTO student_learning_progress_history
                    (student_id, skill_name, normalized_skill_name, from_status, to_status, actor_user_id)
                VALUES (1, 'Python', 'python', NULL, 'IN_PROGRESS', 1)
                """);

        assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
                "DELETE FROM applications WHERE id = 1"
        ));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO application_status_history (application_id, to_status)
                VALUES (1, 'SELECTED')
                """));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO student_learning_progress_history
                    (student_id, skill_name, normalized_skill_name, to_status)
                VALUES (1, 'Python', 'python', 'STARTED')
                """));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO student_learning_progress_history
                    (student_id, skill_name, normalized_skill_name, to_status)
                VALUES (404, 'Python', 'python', 'IN_PROGRESS')
                """));
    }

    private void assertIndexExists(String indexName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.INDEXES WHERE INDEX_NAME = ?",
                Integer.class,
                indexName
        );
        assertEquals(1, count, "Expected index " + indexName);
    }
}
