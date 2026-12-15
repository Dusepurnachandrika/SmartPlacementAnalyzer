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

class V7MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV7AgainstAnInMemoryV6Baseline() {
        String databaseName = "coding_catalog_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("CREATE TABLE v6_baseline_marker (id BIGINT NOT NULL PRIMARY KEY)");
        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("6"))
                .target(MigrationVersion.fromVersion("7"))
                .load();
        flyway.migrate();
    }

    @Test
    void appliesV7AndSeedsTheCuratedProblemsTopicsExamplesAndHints() {
        assertEquals("7", flyway.info().current().getVersion().getVersion());
        assertEquals(25, count("coding_problems"));
        assertEquals(12, count("coding_topics"));
        assertEquals(25, count("coding_problem_examples"));
        assertEquals(50, count("coding_problem_hints"));
        assertEquals(26, count("coding_problem_topics"));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM coding_problems WHERE slug = 'find-pair-target-sum' AND is_published = TRUE",
                Integer.class
        ));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM coding_topics WHERE normalized_identifier = 'dynamic-programming'",
                Integer.class
        ));
    }

    @Test
    void catalogConstraintsRejectDuplicateSlugsInvalidEnumsAndDanglingRelationships() {
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO coding_problems (
                    title, slug, statement, difficulty, platform_reference,
                    constraints_text, input_description, output_description
                )
                VALUES (
                    'Duplicate slug', 'find-pair-target-sum', 'Statement',
                    'EASY', 'CUSTOM', 'Constraints', 'Input', 'Output'
                )
                """));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO coding_problems (
                    title, slug, statement, difficulty, platform_reference,
                    constraints_text, input_description, output_description
                )
                VALUES (
                    'Invalid difficulty', 'invalid-difficulty', 'Statement',
                    'TRIVIAL', 'CUSTOM', 'Constraints', 'Input', 'Output'
                )
                """));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO coding_problem_topics (problem_id, topic_id)
                VALUES (99999, 1)
                """));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO coding_problem_examples (
                    problem_id, example_order, input_text, expected_output
                )
                VALUES (1, 0, 'input', 'output')
                """));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update("""
                INSERT INTO coding_problem_topics (problem_id, topic_id)
                VALUES (1, 1)
                """));
    }

    private int count(String tableName) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableName, Integer.class);
    }
}
