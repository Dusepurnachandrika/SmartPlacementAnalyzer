package com.smartplacement.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtTokenService jwtTokenService,
            RestSecurityErrorHandler securityErrorHandler) throws Exception {
        http
                .cors(cors -> {})
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers("/api/health/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/**").denyAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/company-users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/companies/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/companies/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/companies/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/companies/**").hasRole("ADMIN")
                        .requestMatchers("/api/companies/**").hasAnyRole("STUDENT", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/jobs/**").hasAnyRole("ADMIN", "COMPANY")
                        .requestMatchers(HttpMethod.PUT, "/api/jobs/**").hasAnyRole("ADMIN", "COMPANY")
                        .requestMatchers(HttpMethod.PATCH, "/api/jobs/**").hasAnyRole("ADMIN", "COMPANY")
                        .requestMatchers(HttpMethod.DELETE, "/api/jobs/**").hasAnyRole("ADMIN", "COMPANY")
                        .requestMatchers(HttpMethod.GET, "/api/jobs/*/skill-match").hasRole("STUDENT")
                        .requestMatchers("/api/jobs/**").hasAnyRole("STUDENT", "COMPANY", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/applications").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/applications/external").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/applications/*/details").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/applications/*/status")
                        .hasAnyRole("STUDENT", "COMPANY", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/applications/*/withdraw").hasRole("STUDENT")
                        .requestMatchers("/api/applications", "/api/applications/**")
                        .hasAnyRole("STUDENT", "COMPANY", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/students/me/skill-recommendations")
                        .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/students/me/learning-roadmap")
                        .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/students/me/external-opportunities")
                        .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/students/me/learning-roadmap/progress")
                        .hasRole("STUDENT")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/students/me/placement-analytics",
                                "/api/students/me/application-history",
                                "/api/students/me/learning-progress-history"
                        ).hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/students/me/dashboard").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/students/me/profile").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/students/me/profile").hasRole("STUDENT")
                        .requestMatchers("/api/students/me/skills").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/students/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/students/**").hasRole("ADMIN")
                        .requestMatchers("/api/students/**").hasAnyRole("STUDENT", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/coding/execute").hasRole("STUDENT")
                        .requestMatchers("/api/coding/**").hasRole("STUDENT")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtTokenService, securityErrorHandler),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:}") String allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        if (allowedOrigins != null && !allowedOrigins.isBlank()) {
            List<String> origins = Arrays.stream(allowedOrigins.split(",", -1))
                    .map(String::trim)
                    .toList();
            if (origins.stream().anyMatch(origin -> origin.isBlank() || origin.contains("*"))) {
                throw new IllegalStateException("app.cors.allowed-origins must specify explicit origins");
            }
            configuration.setAllowedOrigins(origins);
        }
        configuration.setAllowedMethods(List.of(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()
        ));
        configuration.setAllowedHeaders(List.of(
                HttpHeaders.AUTHORIZATION,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT
        ));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
