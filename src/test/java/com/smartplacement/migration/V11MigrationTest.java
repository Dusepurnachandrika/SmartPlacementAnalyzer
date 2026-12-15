package com.smartplacement.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class V11MigrationTest {

    private JdbcTemplate jdbcTemplate;
    private Flyway flyway;

    @BeforeEach
    void migrateOnlyV11AgainstAnInMemoryV10Baseline() {
        String databaseName = "pair_sum_test_case_" + UUID.randomUUID().toString().replace("-", "");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + databaseName + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE coding_problem_test_cases (
                    id BIGINT NOT NULL PRIMARY KEY,
                    problem_id BIGINT NOT NULL,
                    test_order INT NOT NULL,
                    stdin TEXT NOT NULL,
                    expected_output TEXT NOT NULL,
                    is_hidden BOOLEAN NOT NULL
                )
                """);
        jdbcTemplate.update(
                "INSERT INTO coding_problem_test_cases VALUES (1, 1, 2, ?, ?, TRUE)",
                "4\n3 2 4\n6\n", "[1, 2]"
        );
        jdbcTemplate.update(
                "INSERT INTO coding_problem_test_cases VALUES (2, 1, 3, ?, ?, TRUE)",
                "3\n1 2 3\n6\n", "[0, 0]"
        );

        flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion(MigrationVersion.fromVersion("10"))
                .target(MigrationVersion.fromVersion("11"))
                .load();
        flyway.migrate();
    }

    @Test
    void repairsOnlyTheMalformedSeededPairSumCase() {
        assertEquals("11", flyway.info().current().getVersion().getVersion());
        assertEquals("3\n3 2 4\n6\n", jdbcTemplate.queryForObject(
                "SELECT stdin FROM coding_problem_test_cases WHERE id = 1", String.class));
        assertEquals("[1, 2]", jdbcTemplate.queryForObject(
                "SELECT expected_output FROM coding_problem_test_cases WHERE id = 1", String.class));
        assertEquals("3\n1 2 3\n6\n", jdbcTemplate.queryForObject(
                "SELECT stdin FROM coding_problem_test_cases WHERE id = 2", String.class));
    }
}
