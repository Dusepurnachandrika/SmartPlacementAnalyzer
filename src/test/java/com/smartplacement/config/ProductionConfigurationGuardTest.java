package com.smartplacement.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.smartplacement.user.DevelopmentAdminBootstrap;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;

class ProductionConfigurationGuardTest {

    private static final String VALID_JWT_SECRET = "test-only-signing-key-with-at-least-32-bytes";

    @Test
    void prodProfileLoadsSafetyGuardAndExcludesDevelopmentBootstrap() {
        assertProductionProfileLoadsSafely("prod");
    }

    @Test
    void productionAliasLoadsSafetyGuardAndExcludesDevelopmentBootstrap() {
        assertProductionProfileLoadsSafely("production");
    }

    @Test
    void acceptsCompleteProductionConfigurationWithoutDevelopmentBootstrap() {
        assertDoesNotThrow(() -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://placements.example.com,https://admin.example.com",
                false,
                true,
                "http://piston.internal:2000"
        ));
    }

    @Test
    void rejectsShortJwtSecrets() {
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                "too-short",
                3600,
                "https://placements.example.com",
                false,
                true,
                "http://piston.internal:2000"
        ));
    }

    @Test
    void rejectsEnabledDevelopmentAdminBootstrap() {
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://placements.example.com",
                true,
                true,
                "http://piston.internal:2000"
        ));
    }

    @Test
    void rejectsInsecureOrWildcardCorsOrigins() {
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "http://placements.example.com",
                false,
                true,
                "http://piston.internal:2000"
        ));
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://*",
                false,
                true,
                "http://piston.internal:2000"
        ));
    }

    @Test
    void rejectsNonMysqlDatabaseAndInvalidPistonConfiguration() {
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:h2:mem:production",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://placements.example.com",
                false,
                true,
                "http://piston.internal:2000"
        ));
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://placements.example.com",
                false,
                true,
                "file:///etc/passwd"
        ));
    }

    @Test
    void allowsProductionConfigurationWithoutPistonWhenExecutionIsDisabled() {
        assertDoesNotThrow(() -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://placements.example.com",
                false,
                false,
                ""
        ));
    }

    @Test
    void requiresPistonConfigurationWhenExecutionIsEnabled() {
        assertThrows(IllegalStateException.class, () -> new ProductionConfigurationGuard(
                "jdbc:mysql://db.internal:3306/smart_placement_db",
                "placement_app",
                "test-only-database-password",
                VALID_JWT_SECRET,
                3600,
                "https://placements.example.com",
                false,
                true,
                ""
        ));
    }

    private void assertProductionProfileLoadsSafely(String profile) {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(
                        ProductionConfigurationGuard.class,
                        DevelopmentAdminBootstrap.class)
                .withPropertyValues(
                        "spring.profiles.active=" + profile,
                        "DB_URL=jdbc:mysql://db.internal:3306/smart_placement_db",
                        "DB_USERNAME=placement_app",
                        "DB_PASSWORD=test-only-database-password",
                        "JWT_SECRET=" + VALID_JWT_SECRET,
                        "APP_CORS_ALLOWED_ORIGINS=https://placements.example.com")
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    assertNotNull(context.getBean(ProductionConfigurationGuard.class));
                    assertFalse(context.containsBean("developmentAdminBootstrap"));
                    assertEquals(
                            "jdbc:mysql://db.internal:3306/smart_placement_db",
                            context.getEnvironment().getProperty("spring.datasource.url"));
                    assertEquals("validate",
                            context.getEnvironment().getProperty("spring.jpa.hibernate.ddl-auto"));
                    assertEquals("true",
                            context.getEnvironment().getProperty("spring.flyway.clean-disabled"));
                    assertEquals("true",
                            context.getEnvironment().getProperty("spring.flyway.validate-on-migrate"));
                    assertEquals("health",
                            context.getEnvironment().getProperty("management.endpoints.web.exposure.include"));
                    assertEquals("never",
                            context.getEnvironment().getProperty("server.error.include-message"));
                    assertEquals("false",
                            context.getEnvironment().getProperty("app.bootstrap.admin.enabled"));
                    assertEquals("false",
                            context.getEnvironment().getProperty("app.coding.execution.enabled"));
                });
    }
}
