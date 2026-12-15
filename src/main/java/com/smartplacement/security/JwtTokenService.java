package com.smartplacement.security;

import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final String secret;
    private final long expirationSeconds;

    public JwtTokenService(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-seconds:3600}") long expirationSeconds) {
        this.secret = secret;
        this.expirationSeconds = expirationSeconds;
    }

    public String generateToken(User user) {
        Instant issuedAt = Instant.now();

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("email", user.getEmail())
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plusSeconds(expirationSeconds)))
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    public JwtPrincipal validateToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object rawUserId = claims.get("userId");
        String email = claims.get("email", String.class);
        String subject = claims.getSubject();
        String roleName = claims.get("role", String.class);

        if (!(rawUserId instanceof Number userId)
                || userId.longValue() <= 0
                || email == null
                || email.isBlank()
                || !email.equals(subject)
                || claims.getExpiration() == null
                || roleName == null) {
            throw new JwtException("JWT is missing required claims");
        }

        try {
            return new JwtPrincipal(userId.longValue(), email, UserRole.valueOf(roleName));
        } catch (IllegalArgumentException exception) {
            throw new JwtException("JWT contains an invalid role", exception);
        }
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secret.isBlank() || keyBytes.length < 32 || expirationSeconds <= 0) {
            throw new JwtConfigurationException(
                    "JWT signing is not configured; set JWT_SECRET to at least 32 bytes and use a positive expiration");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
