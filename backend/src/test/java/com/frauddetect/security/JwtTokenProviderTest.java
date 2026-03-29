package com.frauddetect.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(
            "test-secret-key-that-is-at-least-256-bits-long-for-hs256", 86400000L
        );
    }

    @Test
    void generateAndValidateToken() {
        String token = tokenProvider.generateToken("admin", "ADMIN");
        assertThat(token).isNotBlank();
        assertThat(tokenProvider.validateToken(token)).isTrue();
    }

    @Test
    void getUsernameFromToken() {
        String token = tokenProvider.generateToken("analyst1", "ANALYST");
        assertThat(tokenProvider.getUsername(token)).isEqualTo("analyst1");
    }

    @Test
    void getRoleFromToken() {
        String token = tokenProvider.generateToken("admin", "ADMIN");
        assertThat(tokenProvider.getRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void invalidTokenReturnsFalse() {
        assertThat(tokenProvider.validateToken("invalid.token.here")).isFalse();
        assertThat(tokenProvider.validateToken("")).isFalse();
        assertThat(tokenProvider.validateToken(null)).isFalse();
    }

    @Test
    void expiredTokenReturnsFalse() {
        JwtTokenProvider shortLived = new JwtTokenProvider(
            "test-secret-key-that-is-at-least-256-bits-long-for-hs256", -1000L
        );
        String token = shortLived.generateToken("user", "ANALYST");
        assertThat(shortLived.validateToken(token)).isFalse();
    }
}
