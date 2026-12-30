package com.findit.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceEdgeTest {

    private static final String SECRET =
            "findit-test-secret-key-with-more-than-32-characters-long";

    @Test
    void rejectsBlankToken() {
        assertFalse(new JwtService(SECRET, 3600000L).isValid(" "));
    }

    @Test
    void rejectsEmptyToken() {
        assertFalse(new JwtService(SECRET, 3600000L).isValid(""));
    }

    @Test
    void rejectsNullToken() {
        assertFalse(new JwtService(SECRET, 3600000L).isValid(null));
    }

    @Test
    void preservesEmailWithPlusAndDots() {
        JwtService service = new JwtService(SECRET, 3600000L);
        String email = "first.last+findit@test.com";

        String token = service.generateToken(email, "STUDENT", 10L);

        assertEquals(email, service.extractEmail(token));
        assertTrue(service.isValid(token));
    }

    @Test
    void supportsDifferentUserRoles() {
        JwtService service = new JwtService(SECRET, 3600000L);

        for (String role : new String[]{"STUDENT", "STAFF", "ADMIN", "MODERATOR"}) {
            String token = service.generateToken("user@test.com", role, 1L);
            assertTrue(service.isValid(token));
        }
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtService service = new JwtService(SECRET, 3600000L);
        JwtService another = new JwtService(
                "another-test-secret-key-with-more-than-32-characters", 3600000L);

        String token = another.generateToken("user@test.com", "STUDENT", 1L);

        assertFalse(service.isValid(token));
    }
}
