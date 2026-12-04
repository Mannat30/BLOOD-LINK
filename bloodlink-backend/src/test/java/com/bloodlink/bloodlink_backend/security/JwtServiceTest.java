
package com.bloodlink.bloodlink_backend.security;

import com.bloodlink.bloodlink_backend.entity.User;

import io.jsonwebtoken.JwtException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    private User user;

    private final String secret =
            "mySuperSecretKeyForBloodLinkApplicationJwt2026";

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        jwtService = new JwtService();

        ReflectionTestUtils.setField(
                jwtService,
                "secret",
                secret
        );

        user = new User();

        user.setEmail("mannat@example.com");
        user.setName("Mannat");
    }

    // ==========================================
    // TEST 1: GENERATE TOKEN
    // ==========================================

    @Test
    void shouldGenerateToken() {

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isBlank());

        assertEquals(
                3,
                token.split("\\.").length
        );
    }

    // ==========================================
    // TEST 2: EXTRACT USERNAME
    // ==========================================

    @Test
    void shouldExtractUsernameFromToken() {

        String token = jwtService.generateToken(user);

        String username = jwtService.extractUsername(token);

        assertEquals(
                "mannat@example.com",
                username
        );
    }

    // ==========================================
    // TEST 3: EXTRACT EXPIRATION
    // ==========================================

    @Test
    void shouldExtractExpirationFromToken() {

        Date before = new Date();

        String token = jwtService.generateToken(user);

        Date expiration = jwtService.extractExpiration(token);

        assertNotNull(expiration);

        assertTrue(expiration.after(before));
    }

    // ==========================================
    // TEST 4: VALID TOKEN
    // ==========================================

    @Test
    void shouldValidateCorrectToken() {

        String token = jwtService.generateToken(user);

        boolean valid = jwtService.isTokenValid(
                token,
                user
        );

        assertTrue(valid);
    }

    // ==========================================
    // TEST 5: WRONG USER
    // ==========================================

    @Test
    void shouldRejectTokenForDifferentUser() {

        String token = jwtService.generateToken(user);

        User anotherUser = new User();

        anotherUser.setEmail("other@example.com");

        boolean valid = jwtService.isTokenValid(
                token,
                anotherUser
        );

        assertFalse(valid);
    }

    // ==========================================
    // TEST 6: TAMPERED TOKEN
    // ==========================================

    @Test
    void shouldRejectTamperedToken() {

        String token = jwtService.generateToken(user);

        String[] parts = token.split("\\.");

        assertEquals(3, parts.length);

        String signature = parts[2];

        // Change the FIRST signature character.
        // This guarantees a different decoded signature.
        char replacement =
                signature.charAt(0) == 'A' ? 'B' : 'A';

        String tamperedSignature =
                replacement + signature.substring(1);

        String tamperedToken =
                parts[0] + "." +
                        parts[1] + "." +
                        tamperedSignature;

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUsername(tamperedToken)
        );
    }
}
