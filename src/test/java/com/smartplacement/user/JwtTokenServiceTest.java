package com.smartplacement.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.smartplacement.security.JwtTokenService;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtTokenServiceTest {

    private static final String SECRET = "a-test-signing-key-with-at-least-32-bytes";

    @Test
    void generatedTokenContainsUserClaimsAndCanBeVerified() {
        User user = new User();
        user.setId(42L);
        user.setEmail("student@example.com");
        user.setRole(UserRole.STUDENT);

        String token = new JwtTokenService(SECRET, 3600).generateToken(user);
        SecretKey verificationKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        var claims = Jwts.parser().verifyWith(verificationKey).build()
                .parseSignedClaims(token).getPayload();

        assertEquals("student@example.com", claims.getSubject());
        assertEquals(42L, ((Number) claims.get("userId")).longValue());
        assertEquals("STUDENT", claims.get("role"));
    }

    @Test
    void rejectsSignedTokenWithoutExpiration() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("student@example.com")
                .claim("email", "student@example.com")
                .claim("userId", 42L)
                .claim("role", "STUDENT")
                .issuedAt(Date.from(Instant.now()))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        assertThrows(JwtException.class, () -> new JwtTokenService(SECRET, 3600).validateToken(token));
    }

    @Test
    void rejectsTokenSignedWithDifferentKey() {
        SecretKey otherKey = Keys.hmacShaKeyFor(
                "another-test-signing-key-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8));
        Instant issuedAt = Instant.now();
        String token = Jwts.builder()
                .subject("student@example.com")
                .claim("email", "student@example.com")
                .claim("userId", 42L)
                .claim("role", "STUDENT")
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plusSeconds(3600)))
                .signWith(otherKey, Jwts.SIG.HS256)
                .compact();

        assertThrows(JwtException.class, () -> new JwtTokenService(SECRET, 3600).validateToken(token));
    }
}
