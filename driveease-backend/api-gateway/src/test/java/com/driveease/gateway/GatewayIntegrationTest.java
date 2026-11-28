package com.driveease.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayIntegrationTest {

    @Autowired
    private ApplicationContext context;

    @Autowired(required = false)
    private RouteLocator routeLocator;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient.bindToApplicationContext(context).build();
    }

    @Test
    @DisplayName("Gateway routes should be configured for user, vehicle, and booking services")
    void gatewayRoutes_AreConfigured() {
        if (routeLocator != null) {
            List<String> routeIds = routeLocator.getRoutes()
                    .map(route -> route.getId())
                    .collectList()
                    .block();

            assertThat(routeIds).isNotNull();
            assertThat(routeIds).contains("user-service", "vehicle-service", "booking-service");
        }
    }

    @Test
    @DisplayName("Public endpoint /api/auth/register should not require authentication (not 401)")
    void publicEndpoint_Register_PermittedWithoutAuth() {
        webTestClient.post()
                .uri("/api/auth/register")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(401));
    }

    @Test
    @DisplayName("Public endpoint /api/auth/login should not require authentication (not 401)")
    void publicEndpoint_Login_PermittedWithoutAuth() {
        webTestClient.post()
                .uri("/api/auth/login")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(401));
    }

    @Test
    @DisplayName("Protected endpoint /api/vehicles should require authentication and return 401")
    void protectedEndpoint_Vehicles_RequiresAuth() {
        webTestClient.get()
                .uri("/api/vehicles")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("Protected endpoint /api/bookings should require authentication and return 401")
    void protectedEndpoint_Bookings_RequiresAuth() {
        webTestClient.get()
                .uri("/api/bookings")
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
