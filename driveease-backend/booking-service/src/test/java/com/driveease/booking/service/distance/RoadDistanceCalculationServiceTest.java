package com.driveease.booking.service.distance;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoadDistanceCalculationServiceTest {

    private RoadDistanceCalculationServiceImpl distanceService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        // Provider enabled with default configuration and known road table fallback
        distanceService = new RoadDistanceCalculationServiceImpl(
                objectMapper,
                "https://router.project-osrm.org",
                "",
                5000,
                true
        );
    }

    @Test
    @DisplayName("calculateDistance - Curated road distance between Hyderabad and Bangalore")
    void calculateDistance_HyderabadToBangalore_Success() {
        BigDecimal distance = distanceService.calculateDistance("Hyderabad", "Bangalore");

        assertThat(distance).isNotNull();
        assertThat(distance).isGreaterThan(BigDecimal.ZERO);
        assertThat(distance.scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("calculateDistance - Null or blank source throws IllegalArgumentException")
    void calculateDistance_BlankSource_ThrowsException() {
        assertThatThrownBy(() -> distanceService.calculateDistance("", "Bangalore"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Source place cannot be empty");

        assertThatThrownBy(() -> distanceService.calculateDistance(null, "Bangalore"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Source place cannot be empty");
    }

    @Test
    @DisplayName("calculateDistance - Null or blank destination throws IllegalArgumentException")
    void calculateDistance_BlankDestination_ThrowsException() {
        assertThatThrownBy(() -> distanceService.calculateDistance("Hyderabad", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Destination place cannot be empty");

        assertThatThrownBy(() -> distanceService.calculateDistance("Hyderabad", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Destination place cannot be empty");
    }

    @Test
    @DisplayName("calculateDistance - Same source and destination throws IllegalArgumentException")
    void calculateDistance_SameSourceAndDestination_ThrowsException() {
        assertThatThrownBy(() -> distanceService.calculateDistance("Hyderabad", "Hyderabad"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("same place");
    }

    @Test
    @DisplayName("calculateDistance - Unknown location and unavailable provider throws DistanceCalculationException")
    void calculateDistance_UnknownLocation_ThrowsException() {
        assertThatThrownBy(() -> distanceService.calculateDistance("UnknownCity12345", "UnknownCity98765"))
                .isInstanceOf(DistanceCalculationException.class)
                .hasMessageContaining("Unable to calculate road distance");
    }
}
