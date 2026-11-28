package com.bankcore.identity.security;

import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Test
    void generateAndValidateToken_validUser_returnsTrue() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900000L);
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);

        String token = jwtService.generateAccessToken(user);

        assertEquals("alice@example.com", jwtService.extractEmail(token));
        assertTrue(jwtService.isTokenValid(token, "alice@example.com"));
        assertFalse(jwtService.isTokenValid(token, "other@example.com"));
    }

    @Test
    void isTokenValid_expiredToken_returnsFalse() {
        JwtService jwtService = new JwtService(TEST_SECRET, -1000L);
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);

        String expiredToken = jwtService.generateAccessToken(user);

        assertFalse(jwtService.isTokenValid(expiredToken, "alice@example.com"));
    }

    @Test
    void isTokenValid_malformedToken_returnsFalse() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900000L);

        assertFalse(jwtService.isTokenValid("not.a.valid.jwt", "alice@example.com"));
    }
}
