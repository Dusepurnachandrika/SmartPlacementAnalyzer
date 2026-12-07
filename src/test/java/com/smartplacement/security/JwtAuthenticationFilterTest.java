package com.smartplacement.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartplacement.user.UserRole;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "a-test-signing-key-with-at-least-32-bytes";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validTokenCreatesRoleBasedAuthentication() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                new JwtTokenService(SECRET, 3600),
                new RestSecurityErrorHandler()
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + createToken(Instant.now().plusSeconds(3600)));
        MockHttpServletResponse response = new MockHttpServletResponse();
        Authentication[] authentication = new Authentication[1];

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                authentication[0] = SecurityContextHolder.getContext().getAuthentication());

        JwtPrincipal principal = assertInstanceOf(JwtPrincipal.class, authentication[0].getPrincipal());
        assertEquals(42L, principal.userId());
        assertEquals("student@example.com", principal.email());
        assertEquals(UserRole.STUDENT, principal.role());
        assertTrue(authentication[0].getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_STUDENT")));
    }

    @Test
    void expiredTokenReturnsUnauthorized() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                new JwtTokenService(SECRET, 3600),
                new RestSecurityErrorHandler()
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + createToken(Instant.now().minusSeconds(1)));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            throw new AssertionError("Expired token must not reach the application");
        });

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Invalid or expired JWT token"));
    }

    private String createToken(Instant expiresAt) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Instant issuedAt = expiresAt.isBefore(Instant.now())
                ? expiresAt.minusSeconds(60)
                : Instant.now();
        return Jwts.builder()
                .subject("student@example.com")
                .claim("email", "student@example.com")
                .claim("userId", 42L)
                .claim("role", "STUDENT")
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}
