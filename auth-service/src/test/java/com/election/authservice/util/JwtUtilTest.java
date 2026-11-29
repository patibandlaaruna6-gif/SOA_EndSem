package com.election.authservice.util;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private final String testSecret = "404E635266556A586E3272357538782F413F4428472B4B6250655368566D5970";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", testSecret);
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3600000L);
    }

    @Test
    void testGenerateAndValidateToken() {
        String username = "voter1";
        String role = "VOTER";
        Long userId = 101L;

        String token = jwtUtil.generateToken(username, role, userId);

        assertNotNull(token);
        assertTrue(jwtUtil.validateToken(token, username));
        assertEquals(username, jwtUtil.extractUsername(token));
        assertEquals(role, jwtUtil.extractRole(token));
        assertEquals(userId, jwtUtil.extractUserId(token));
    }

    @Test
    void testClaimsExtraction() {
        String token = jwtUtil.generateToken("adminUser", "ADMIN", 1L);

        Claims claims = jwtUtil.extractAllClaims(token);
        assertEquals("adminUser", claims.getSubject());
        assertEquals("ADMIN", claims.get("role", String.class));
        assertEquals(1L, claims.get("userId", Long.class));
        assertFalse(jwtUtil.isTokenExpired(token));
    }
}
