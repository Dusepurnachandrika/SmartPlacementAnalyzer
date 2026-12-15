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

class V10MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV10AgainstAnInMemoryV9Baseline() {
        String databaseName = "coding_submission_output_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE coding_submissions (
                    id BIGINT NOT NULL PRIMARY KEY,
                    stdout TEXT,
                    stderr TEXT,
                    compile_output TEXT
                )
                """);
        jdbcTemplate.update(
                "INSERT INTO coding_submissions (id, stdout, stderr, compile_output) VALUES (1, ?, ?, ?)",
                "hidden input", "runtime details", "compiler details"
        );
        jdbcTemplate.update(
                "INSERT INTO coding_submissions (id) VALUES (2)"
        );

        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("9"))
                .target(MigrationVersion.fromVersion("10"))
                .load();
        flyway.migrate();
    }

    @Test
    void clearsPreviouslyPersistedExecutionOutputWithoutChangingSubmissionRows() {
        assertEquals("10", flyway.info().current().getVersion().getVersion());
        assertNull(jdbcTemplate.queryForObject(
                "SELECT stdout FROM coding_submissions WHERE id = 1", String.class));
        assertNull(jdbcTemplate.queryForObject(
                "SELECT stderr FROM coding_submissions WHERE id = 1", String.class));
        assertNull(jdbcTemplate.queryForObject(
                "SELECT compile_output FROM coding_submissions WHERE id = 1", String.class));
        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM coding_submissions", Integer.class));
    }
}
