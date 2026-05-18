package com.booknest.auth.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private final String secret = "booknest-super-secret-key-for-jwt-token-generation-2024";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", secret);
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3600000L); // 1 hour
        ReflectionTestUtils.setField(jwtUtil, "refreshExpiration", 86400000L); // 24 hours
    }

    @Test
    void generateToken_success() {
        String token = jwtUtil.generateToken("test@example.com", "CUSTOMER", 1);
        assertThat(token).isNotNull();
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("test@example.com");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("CUSTOMER");
    }

    @Test
    void validateToken_validToken_returnsTrue() {
        String token = jwtUtil.generateToken("test@example.com", "CUSTOMER", 1);
        assertThat(jwtUtil.validateToken(token)).isTrue();
    }

    @Test
    void validateToken_invalidToken_returnsFalse() {
        assertThat(jwtUtil.validateToken("invalid.token.here")).isFalse();
    }

    @Test
    void isTokenExpired_notExpired_returnsFalse() {
        String token = jwtUtil.generateToken("test@example.com", "CUSTOMER", 1);
        assertThat(jwtUtil.isTokenExpired(token)).isFalse();
    }

    @Test
    void generateRefreshToken_success() {
        String token = jwtUtil.generateRefreshToken("test@example.com");
        assertThat(token).isNotNull();
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("test@example.com");
    }
}
