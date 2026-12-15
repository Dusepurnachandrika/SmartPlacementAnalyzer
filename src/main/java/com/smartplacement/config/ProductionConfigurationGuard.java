package com.smartplacement.config;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile({"prod", "production"})
public class ProductionConfigurationGuard {

    public ProductionConfigurationGuard(
            @Value("${spring.datasource.url}") String datasourceUrl,
            @Value("${spring.datasource.username}") String datasourceUsername,
            @Value("${spring.datasource.password}") String datasourcePassword,
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.expiration-seconds:3600}") long jwtExpirationSeconds,
            @Value("${app.cors.allowed-origins}") String allowedOrigins,
            @Value("${app.bootstrap.admin.enabled:false}") boolean adminBootstrapEnabled,
            @Value("${app.coding.execution.enabled:false}") boolean codeExecutionEnabled,
            @Value("${app.coding.execution.piston-base-url:}") String pistonBaseUrl) {
        if (isBlank(datasourceUrl) || !datasourceUrl.startsWith("jdbc:mysql://")) {
            throw new IllegalStateException("DB_URL must be a MySQL JDBC URL in production");
        }
        if (isBlank(datasourceUsername) || isBlank(datasourcePassword)) {
            throw new IllegalStateException("DB_USERNAME and DB_PASSWORD are required in production");
        }
        if (isBlank(jwtSecret)
                || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32
                || jwtExpirationSeconds <= 0) {
            throw new IllegalStateException(
                    "JWT_SECRET must be at least 32 bytes and APP_JWT_EXPIRATION_SECONDS must be positive");
        }
        validateAllowedOrigins(allowedOrigins);
        if (adminBootstrapEnabled) {
            throw new IllegalStateException("Admin bootstrap must be disabled in production");
        }
        if (codeExecutionEnabled) {
            validatePistonBaseUrl(pistonBaseUrl);
        }
    }

    private static void validateAllowedOrigins(String allowedOrigins) {
        if (isBlank(allowedOrigins)) {
            throw new IllegalStateException("APP_CORS_ALLOWED_ORIGINS is required in production");
        }
        boolean invalidOrigin = Arrays.stream(allowedOrigins.split(",", -1))
                .map(String::trim)
                .anyMatch(origin -> !isHttpsOrigin(origin));
        if (invalidOrigin) {
            throw new IllegalStateException(
                    "APP_CORS_ALLOWED_ORIGINS must contain explicit HTTPS origins without paths or wildcards");
        }
    }

    private static boolean isHttpsOrigin(String value) {
        if (isBlank(value) || value.contains("*")) {
            return false;
        }
        try {
            URI origin = URI.create(value);
            return "https".equalsIgnoreCase(origin.getScheme())
                    && origin.getHost() != null
                    && origin.getUserInfo() == null
                    && (origin.getRawPath() == null || origin.getRawPath().isEmpty())
                    && origin.getQuery() == null
                    && origin.getFragment() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static void validatePistonBaseUrl(String pistonBaseUrl) {
        if (isBlank(pistonBaseUrl)) {
            throw new IllegalStateException("PISTON_BASE_URL is required in production");
        }
        try {
            URI baseUrl = URI.create(pistonBaseUrl);
            if (!("http".equalsIgnoreCase(baseUrl.getScheme())
                    || "https".equalsIgnoreCase(baseUrl.getScheme()))
                    || baseUrl.getHost() == null
                    || baseUrl.getUserInfo() != null
                    || baseUrl.getQuery() != null
                    || baseUrl.getFragment() != null) {
                throw new IllegalStateException("PISTON_BASE_URL must be a valid HTTP(S) service URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("PISTON_BASE_URL must be a valid HTTP(S) service URL");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
