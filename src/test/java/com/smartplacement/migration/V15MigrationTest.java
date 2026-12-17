package com.smartplacement.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class V15MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV15AgainstAnInMemoryV14Baseline() {
        String databaseName = "entry_level_requirement_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE jobs (
                    id BIGINT NOT NULL PRIMARY KEY,
                    experience_requirement ENUM('ANY', 'FRESHER', 'EXPERIENCED')
                        NOT NULL DEFAULT 'ANY'
                )
                """);
        jdbcTemplate.update("INSERT INTO jobs (id, experience_requirement) VALUES (1, 'FRESHER')");
        jdbcTemplate.update("INSERT INTO jobs (id, experience_requirement) VALUES (2, 'EXPERIENCED')");

        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("14"))
                .target(MigrationVersion.fromVersion("15"))
                .load();
        flyway.migrate();
    }

    @Test
    void addsEntryLevelWithoutChangingExistingExperienceValues() {
        assertEquals("15", flyway.info().current().getVersion().getVersion());
        assertEquals("FRESHER", jdbcTemplate.queryForObject(
                "SELECT experience_requirement FROM jobs WHERE id = 1", String.class));
        assertEquals("EXPERIENCED", jdbcTemplate.queryForObject(
                "SELECT experience_requirement FROM jobs WHERE id = 2", String.class));

        jdbcTemplate.update("UPDATE jobs SET experience_requirement = 'ENTRY_LEVEL' WHERE id = 1");
        assertEquals("ENTRY_LEVEL", jdbcTemplate.queryForObject(
                "SELECT experience_requirement FROM jobs WHERE id = 1", String.class));
        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM jobs", Integer.class));
    }
}
