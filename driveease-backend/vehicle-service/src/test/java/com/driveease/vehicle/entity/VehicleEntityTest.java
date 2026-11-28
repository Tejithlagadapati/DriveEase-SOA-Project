package com.driveease.vehicle.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleEntityTest {

    @Test
    @DisplayName("PrePersist onCreate should set timestamps and default status to AVAILABLE when null")
    void onCreate_SetsTimestampsAndDefaultStatus() {
        Vehicle vehicle = new Vehicle();
        vehicle.setRegistrationNumber("MH-02-CD-5678");
        vehicle.setBrand("Honda");
        vehicle.setModel("Civic");
        vehicle.setVehicleType("Sedan");
        vehicle.setYear(2023);
        vehicle.setDailyRate(new BigDecimal("65.00"));

        assertThat(vehicle.getStatus()).isNull();
        assertThat(vehicle.getCreatedAt()).isNull();
        assertThat(vehicle.getUpdatedAt()).isNull();

        vehicle.onCreate();

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(vehicle.getCreatedAt()).isNotNull();
        assertThat(vehicle.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("PrePersist onCreate should preserve already specified status")
    void onCreate_PreservesExistingStatus() {
        Vehicle vehicle = new Vehicle();
        vehicle.setStatus(VehicleStatus.MAINTENANCE);

        vehicle.onCreate();

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    @DisplayName("PreUpdate onUpdate should refresh updatedAt timestamp")
    void onUpdate_RefreshesUpdatedAt() throws InterruptedException {
        Vehicle vehicle = new Vehicle();
        vehicle.onCreate();
        LocalDateTime firstUpdate = vehicle.getUpdatedAt();

        Thread.sleep(10);
        vehicle.onUpdate();

        assertThat(vehicle.getUpdatedAt()).isAfterOrEqualTo(firstUpdate);
    }

    @Test
    @DisplayName("Getters and setters should function correctly")
    void gettersAndSetters_Work() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(10L);
        vehicle.setRegistrationNumber("DL-01-XX-9999");
        vehicle.setBrand("BMW");
        vehicle.setModel("3 Series");
        vehicle.setVehicleType("Luxury");
        vehicle.setYear(2024);
        vehicle.setDailyRate(new BigDecimal("150.00"));
        vehicle.setStatus(VehicleStatus.RENTED);
        LocalDateTime now = LocalDateTime.now();
        vehicle.setCreatedAt(now);
        vehicle.setUpdatedAt(now);

        assertThat(vehicle.getId()).isEqualTo(10L);
        assertThat(vehicle.getRegistrationNumber()).isEqualTo("DL-01-XX-9999");
        assertThat(vehicle.getBrand()).isEqualTo("BMW");
        assertThat(vehicle.getModel()).isEqualTo("3 Series");
        assertThat(vehicle.getVehicleType()).isEqualTo("Luxury");
        assertThat(vehicle.getYear()).isEqualTo(2024);
        assertThat(vehicle.getDailyRate()).isEqualByComparingTo("150.00");
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RENTED);
        assertThat(vehicle.getCreatedAt()).isEqualTo(now);
        assertThat(vehicle.getUpdatedAt()).isEqualTo(now);
    }
}
