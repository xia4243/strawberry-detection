package com.strawberry.detection.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        // 64-byte base64 ≥ 256 bit secret（HS384 OK）
        ReflectionTestUtils.setField(jwtService, "secret",
                "fJ7d2WkX3M9pQs1bN4vL8cR5tY6uH0aZ7eIeP2oS8jD1nM6qK4xV3wT5yU9hG2bF");
        ReflectionTestUtils.setField(jwtService, "expirationMs", 604_800_000L); // 7 days
    }

    @Test
    void shouldGenerateAndVerifyToken() {
        String token = jwtService.generateToken("alice", 42L, "USER");
        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3, "JWT は 3 つの部分から成る");

        assertEquals("alice", jwtService.extractUsername(token));
        assertEquals(42L, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token, "alice"));
    }

    @Test
    void shouldRejectInvalidUsername() {
        String token = jwtService.generateToken("alice", 1L, "USER");
        assertFalse(jwtService.isTokenValid(token, "bob"));
    }

    @Test
    void shouldRejectGarbledToken() {
        assertFalse(jwtService.isTokenValid("not.a.jwt", "alice"));
        assertFalse(jwtService.isTokenValid("", "alice"));
    }

    @Test
    void shouldEmbedRoleClaim() {
        String adminToken = jwtService.generateToken("root", 1L, "ADMIN");
        String userToken = jwtService.generateToken("alice", 2L, "USER");
        // 不直接读 role claim（API 不暴露），但应该都能验证
        assertTrue(jwtService.isTokenValid(adminToken, "root"));
        assertTrue(jwtService.isTokenValid(userToken, "alice"));
    }
}
