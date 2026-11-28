package com.driveease.user.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String TEST_SECRET = "DriveEaseSuperSecretKeyForDevelopmentOnly123456789";
    private static final long EXPIRATION_MS = 3600000; // 1 hour

    private JwtService jwtService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(TEST_SECRET, EXPIRATION_MS);

        SecretKey secretKey = new SecretKeySpec(TEST_SECRET.getBytes(), "HmacSHA256");
        jwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey).build();
    }

    @Test
    @DisplayName("Should generate valid JWT token containing userId, email, and role claims")
    void generateToken_Success() {
        Long userId = 42L;
        String email = "test@driveease.com";
        String role = "CUSTOMER";

        String token = jwtService.generateToken(userId, email, role);

        assertThat(token).isNotBlank();

        Jwt decodedJwt = jwtDecoder.decode(token);
        assertThat(decodedJwt.getSubject()).isEqualTo(email);
        assertThat(decodedJwt.<Long>getClaim("userId")).isEqualTo(userId);
        assertThat(decodedJwt.getClaimAsString("role")).isEqualTo(role);
        assertThat(decodedJwt.getExpiresAt()).isAfter(decodedJwt.getIssuedAt());
    }

    @Test
    @DisplayName("Should generate valid JWT token with ADMIN role")
    void generateToken_AdminRole_Success() {
        String token = jwtService.generateToken(1L, "admin@driveease.com", "ADMIN");

        Jwt decodedJwt = jwtDecoder.decode(token);
        assertThat(decodedJwt.getSubject()).isEqualTo("admin@driveease.com");
        assertThat(decodedJwt.getClaimAsString("role")).isEqualTo("ADMIN");
        assertThat(decodedJwt.<Long>getClaim("userId")).isEqualTo(1L);
    }
}
