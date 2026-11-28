package com.driveease.vehicle.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    private VehicleRequest createValidRequest() {
        VehicleRequest req = new VehicleRequest();
        req.setRegistrationNumber("KA-01-AB-1234");
        req.setBrand("Toyota");
        req.setModel("Corolla");
        req.setVehicleType("Sedan");
        req.setYear(2022);
        req.setDailyRate(new BigDecimal("60.00"));
        return req;
    }

    @Test
    @DisplayName("Valid request should have no validation violations")
    void validRequest_NoViolations() {
        VehicleRequest req = createValidRequest();
        Set<ConstraintViolation<VehicleRequest>> violations = validator.validate(req);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Blank registration number should violate @NotBlank")
    void blankRegistrationNumber_HasViolations() {
        VehicleRequest req = createValidRequest();
        req.setRegistrationNumber("   ");

        Set<ConstraintViolation<VehicleRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("registrationNumber"));
    }

    @Test
    @DisplayName("Null brand, model, or vehicleType should violate @NotBlank")
    void nullRequiredStrings_HaveViolations() {
        VehicleRequest req = createValidRequest();
        req.setBrand(null);
        req.setModel("");
        req.setVehicleType("  ");

        Set<ConstraintViolation<VehicleRequest>> violations = validator.validate(req);
        assertThat(violations).hasSize(3);
    }

    @Test
    @DisplayName("Null year should violate @NotNull")
    void nullYear_HasViolations() {
        VehicleRequest req = createValidRequest();
        req.setYear(null);

        Set<ConstraintViolation<VehicleRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("year"));
    }

    @Test
    @DisplayName("Year before 1900 should violate @Min(1900)")
    void yearBefore1900_HasViolations() {
        VehicleRequest req = createValidRequest();
        req.setYear(1899);

        Set<ConstraintViolation<VehicleRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("year"));
    }

    @Test
    @DisplayName("Null dailyRate should violate @NotNull")
    void nullDailyRate_HasViolations() {
        VehicleRequest req = createValidRequest();
        req.setDailyRate(null);

        Set<ConstraintViolation<VehicleRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("dailyRate"));
    }

    @Test
    @DisplayName("Zero or negative dailyRate should violate @DecimalMin(inclusive=false)")
    void nonPositiveDailyRate_HasViolations() {
        VehicleRequest reqZero = createValidRequest();
        reqZero.setDailyRate(BigDecimal.ZERO);

        Set<ConstraintViolation<VehicleRequest>> violationsZero = validator.validate(reqZero);
        assertThat(violationsZero).anyMatch(v -> v.getPropertyPath().toString().equals("dailyRate"));

        VehicleRequest reqNegative = createValidRequest();
        reqNegative.setDailyRate(new BigDecimal("-10.00"));

        Set<ConstraintViolation<VehicleRequest>> violationsNegative = validator.validate(reqNegative);
        assertThat(violationsNegative).anyMatch(v -> v.getPropertyPath().toString().equals("dailyRate"));
    }
}
