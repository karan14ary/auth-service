package com.example.authservice.auth.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.authservice.role.entity.Role;
import com.example.authservice.user.entity.User;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String ISSUER = "auth-service-test";
    private static final byte[] KEY_BYTES = new byte[32];

    @Test
    void issuesTokenWithExpectedSubjectIssuerAndExpiration() {
        JwtService jwtService = new JwtService(
                Base64.getEncoder().encodeToString(KEY_BYTES), ISSUER, Duration.ofMinutes(15));
        User user = new User("Test User", "test@example.com", "test.user", "hash", new Role("STUDENT"));

        String token = jwtService.issueAccessToken(user);

        assertEquals("test.user", jwtService.extractUsername(token));
        assertEquals(900, jwtService.getAccessTokenTtlSeconds());
    }

    @Test
    void rejectsExpiredToken() {
        SecretKey key = Jwts.SIG.HS256.key().build();
        String expired = Jwts.builder()
                .subject("test.user")
                .issuer(ISSUER)
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        JwtService jwtService = new JwtService(
                Base64.getEncoder().encodeToString(key.getEncoded()), ISSUER, Duration.ofMinutes(15));

        assertThrows(JwtException.class, () -> jwtService.extractUsername(expired));
    }
}
