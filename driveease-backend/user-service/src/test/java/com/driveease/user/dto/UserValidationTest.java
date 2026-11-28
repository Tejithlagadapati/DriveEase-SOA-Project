package com.driveease.user.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    // ==========================================
    // RegisterRequest Validation
    // ==========================================

    @Test
    @DisplayName("Valid RegisterRequest should have no violations")
    void validRegisterRequest_NoViolations() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Valid Name");
        req.setEmail("valid@example.com");
        req.setPassword("validPass123");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Blank name in RegisterRequest should cause violation")
    void blankName_HasViolations() {
        RegisterRequest req = new RegisterRequest();
        req.setName("   ");
        req.setEmail("valid@example.com");
        req.setPassword("validPass123");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("name"));
    }

    @Test
    @DisplayName("Invalid email in RegisterRequest should cause violation")
    void invalidEmail_HasViolations() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Valid Name");
        req.setEmail("not-an-email");
        req.setPassword("validPass123");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("email"));
    }

    @Test
    @DisplayName("Password shorter than 6 characters in RegisterRequest should cause violation")
    void shortPassword_HasViolations() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Valid Name");
        req.setEmail("valid@example.com");
        req.setPassword("12345");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("password"));
    }

    // ==========================================
    // LoginRequest Validation
    // ==========================================

    @Test
    @DisplayName("Valid LoginRequest should have no violations")
    void validLoginRequest_NoViolations() {
        LoginRequest req = new LoginRequest();
        req.setEmail("valid@example.com");
        req.setPassword("secret");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(req);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Blank password in LoginRequest should cause violation")
    void blankPassword_HasViolations() {
        LoginRequest req = new LoginRequest();
        req.setEmail("valid@example.com");
        req.setPassword("  ");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("password"));
    }

    @Test
    @DisplayName("Invalid email in LoginRequest should cause violation")
    void invalidEmailInLogin_HasViolations() {
        LoginRequest req = new LoginRequest();
        req.setEmail("not-valid");
        req.setPassword("secret");

        Set<ConstraintViolation<LoginRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("email"));
    }
}
