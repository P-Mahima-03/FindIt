package com.findit.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET =
            "findit-test-secret-key-with-more-than-32-characters-long";

    private JwtService service() {
        return new JwtService(SECRET, 3600000L);
    }

    @Test
    void generateTokenReturnsNonEmptyToken() {
        String token = service().generateToken("user@test.com", "STUDENT", 1L);
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void extractEmailReturnsTokenSubject() {
        JwtService service = service();
        String token = service.generateToken("user@test.com", "STUDENT", 1L);
        assertEquals("user@test.com", service.extractEmail(token));
    }

    @Test
    void isValidReturnsTrueForValidToken() {
        JwtService service = service();
        String token = service.generateToken("user@test.com", "STUDENT", 1L);
        assertTrue(service.isValid(token));
    }

    @Test
    void isValidReturnsFalseForExpiredToken() {
        JwtService service = new JwtService(SECRET, -1000L);
        String token = service.generateToken("user@test.com", "STUDENT", 1L);
        assertFalse(service.isValid(token));
    }

    @Test
    void isValidReturnsFalseForInvalidSignature() {
        JwtService service = service();
        JwtService another = new JwtService(
                "another-test-secret-key-with-more-than-32-characters",
                3600000L
        );
        String token = another.generateToken("user@test.com", "STUDENT", 1L);
        assertFalse(service.isValid(token));
    }

    @Test
    void isValidReturnsFalseForMalformedToken() {
        assertFalse(service().isValid("not-a-valid-jwt-token"));
    }

    @Test
    void rejectsSignedTokenWithoutExpiration() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder().subject("user@test.com").signWith(key).compact();
        assertFalse(service().isValid(token));
    }

    @Test
    void getExpirationMsReturnsConfiguredDuration() {
        assertEquals(3600000L, service().getExpirationMs());
    }

    @Test
    void generatedTokenContainsExpectedClaims() {
        JwtService service = service();
        String token = service.generateToken("user@test.com", "STAFF", 25L);

        SecretKey key = Keys.hmacShaKeyFor(
                SECRET.getBytes(StandardCharsets.UTF_8)
        );

        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("user@test.com", claims.getSubject());
        assertEquals("STAFF", claims.get("role"));
        assertEquals(25, ((Number) claims.get("uid")).intValue());
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }
}
