package com.smartplacement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:schema-management-test;MODE=MySQL;DB_CLOSE_DELAY=-1;INIT=CREATE TABLE IF NOT EXISTS application_status_history (sentinel INT)",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.flyway.enabled=false",
                "spring.jpa.hibernate.ddl-auto=none"
        }
)
class SchemaManagementConfigurationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void hibernateDoesNotCreateOrUpdateSchemaOutsideFlyway() {
        Integer tableCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.TABLES
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_TYPE = 'BASE TABLE'
                """, Integer.class);

        assertEquals(1, tableCount);

        Integer columnCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_NAME = 'APPLICATION_STATUS_HISTORY'
                """, Integer.class);
        assertEquals(1, columnCount);

        Integer sentinelColumnCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_NAME = 'APPLICATION_STATUS_HISTORY'
                  AND COLUMN_NAME = 'SENTINEL'
                """, Integer.class);
        assertEquals(1, sentinelColumnCount);
    }
}
