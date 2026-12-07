package com.smartplacement.user;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.smartplacement.security.JwtTokenService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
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
}
