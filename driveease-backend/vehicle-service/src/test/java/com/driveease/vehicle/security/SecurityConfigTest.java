package com.driveease.vehicle.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    @DisplayName("jwtAuthenticationConverter should extract role and map to ROLE_ prefixed GrantedAuthority")
    void jwtAuthenticationConverter_ExtractsRole() {
        Converter<Jwt, ? extends AbstractAuthenticationToken> converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = new Jwt(
                "tokenValue",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"),
                Map.of("sub", "admin@driveease.com", "role", "ADMIN", "userId", 1L)
        );

        AbstractAuthenticationToken auth = converter.convert(jwt);

        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("jwtAuthenticationConverter should map CUSTOMER role to ROLE_CUSTOMER")
    void jwtAuthenticationConverter_ExtractsCustomerRole() {
        Converter<Jwt, ? extends AbstractAuthenticationToken> converter =
                securityConfig.jwtAuthenticationConverter();

        Jwt jwt = new Jwt(
                "tokenValue2",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"),
                Map.of("sub", "customer@driveease.com", "role", "CUSTOMER", "userId", 2L)
        );

        AbstractAuthenticationToken auth = converter.convert(jwt);

        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_CUSTOMER");
    }
}
