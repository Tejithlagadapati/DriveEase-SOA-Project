package com.driveease.vehicle.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DriverSecurityTest {

    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    @DisplayName("SecurityConfig - Converts CUSTOMER role correctly to ROLE_CUSTOMER")
    void jwtConverter_CustomerRole() {
        Converter<Jwt, ? extends AbstractAuthenticationToken> converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"),
                Map.of("sub", "customer@driveease.com", "role", "CUSTOMER", "userId", 10L)
        );

        AbstractAuthenticationToken auth = converter.convert(jwt);
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_CUSTOMER");
    }

    @Test
    @DisplayName("SecurityConfig - Converts ADMIN role correctly to ROLE_ADMIN")
    void jwtConverter_AdminRole() {
        Converter<Jwt, ? extends AbstractAuthenticationToken> converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"),
                Map.of("sub", "admin@driveease.com", "role", "ADMIN", "userId", 1L)
        );

        AbstractAuthenticationToken auth = converter.convert(jwt);
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }
}
