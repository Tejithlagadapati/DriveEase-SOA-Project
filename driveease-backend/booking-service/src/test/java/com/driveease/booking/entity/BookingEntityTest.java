package com.driveease.booking.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class BookingEntityTest {

    @Test
    @DisplayName("PrePersist onCreate should set timestamps and default status PENDING when null")
    void onCreate_SetsTimestampsAndDefaultStatus() {
        Booking booking = new Booking();
        booking.setVehicleId(1L);
        booking.setUserId(2L);
        booking.setStartDate(LocalDate.now());
        booking.setEndDate(LocalDate.now().plusDays(3));

        assertThat(booking.getStatus()).isNull();
        assertThat(booking.getCreatedAt()).isNull();
        assertThat(booking.getUpdatedAt()).isNull();

        booking.onCreate();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(booking.getCreatedAt()).isNotNull();
        assertThat(booking.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("PrePersist onCreate should preserve non-null status")
    void onCreate_PreservesExistingStatus() {
        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CONFIRMED);

        booking.onCreate();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("PreUpdate onUpdate should refresh updatedAt timestamp")
    void onUpdate_RefreshesTimestamp() throws InterruptedException {
        Booking booking = new Booking();
        booking.onCreate();
        LocalDateTime firstUpdate = booking.getUpdatedAt();

        Thread.sleep(10);
        booking.onUpdate();

        assertThat(booking.getUpdatedAt()).isAfterOrEqualTo(firstUpdate);
    }

    @Test
    @DisplayName("Getters and setters should work correctly")
    void gettersAndSetters_Work() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setVehicleId(10L);
        booking.setUserId(20L);
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 5);
        booking.setStartDate(start);
        booking.setEndDate(end);
        booking.setStatus(BookingStatus.ACTIVE);
        LocalDateTime now = LocalDateTime.now();
        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);

        assertThat(booking.getId()).isEqualTo(50L);
        assertThat(booking.getVehicleId()).isEqualTo(10L);
        assertThat(booking.getUserId()).isEqualTo(20L);
        assertThat(booking.getStartDate()).isEqualTo(start);
        assertThat(booking.getEndDate()).isEqualTo(end);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.ACTIVE);
        assertThat(booking.getCreatedAt()).isEqualTo(now);
        assertThat(booking.getUpdatedAt()).isEqualTo(now);
    }
}
