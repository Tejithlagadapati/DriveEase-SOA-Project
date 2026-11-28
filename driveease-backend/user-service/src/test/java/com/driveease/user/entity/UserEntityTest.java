package com.driveease.user.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UserEntityTest {

    @Test
    @DisplayName("PrePersist onCreate should set timestamps and default role CUSTOMER when null")
    void onCreate_SetsTimestampsAndDefaultCustomerRole() {
        User user = new User();
        user.setName("Test User");
        user.setEmail("test@example.com");
        user.setPassword("hashedPassword");

        assertThat(user.getRole()).isNull();
        assertThat(user.getCreatedAt()).isNull();
        assertThat(user.getUpdatedAt()).isNull();

        user.onCreate();

        assertThat(user.getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("PrePersist onCreate should preserve already assigned ADMIN role")
    void onCreate_PreservesAdminRole() {
        User user = new User();
        user.setRole(UserRole.ADMIN);

        user.onCreate();

        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    @DisplayName("PreUpdate onUpdate should update updatedAt timestamp")
    void onUpdate_UpdatesTimestamp() throws InterruptedException {
        User user = new User();
        user.onCreate();
        LocalDateTime firstUpdate = user.getUpdatedAt();

        Thread.sleep(10);
        user.onUpdate();

        assertThat(user.getUpdatedAt()).isAfterOrEqualTo(firstUpdate);
    }

    @Test
    @DisplayName("Getters and setters should function correctly")
    void gettersAndSetters_Work() {
        User user = new User();
        user.setId(99L);
        user.setName("Jane Admin");
        user.setEmail("admin@driveease.com");
        user.setPassword("secretPass");
        user.setRole(UserRole.ADMIN);
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        assertThat(user.getId()).isEqualTo(99L);
        assertThat(user.getName()).isEqualTo("Jane Admin");
        assertThat(user.getEmail()).isEqualTo("admin@driveease.com");
        assertThat(user.getPassword()).isEqualTo("secretPass");
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.getCreatedAt()).isEqualTo(now);
        assertThat(user.getUpdatedAt()).isEqualTo(now);
    }
}
