package com.driveease.booking.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BookingRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    private BookingRequest createValidRequest() {
        BookingRequest req = new BookingRequest();
        req.setVehicleId(1L);
        req.setUserId(2L);
        req.setStartDate(LocalDate.now().plusDays(1));
        req.setEndDate(LocalDate.now().plusDays(5));
        req.setSourcePlace("Hyderabad");
        req.setDestinationPlace("Bangalore");
        req.setNumberOfPassengers(4);
        return req;
    }

    @Test
    @DisplayName("Valid booking request should have no validation violations")
    void validRequest_NoViolations() {
        BookingRequest req = createValidRequest();
        Set<ConstraintViolation<BookingRequest>> violations = validator.validate(req);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Null vehicleId should fail validation")
    void nullVehicleId_HasViolations() {
        BookingRequest req = createValidRequest();
        req.setVehicleId(null);

        Set<ConstraintViolation<BookingRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("vehicleId"));
    }

    @Test
    @DisplayName("Null userId should fail validation")
    void nullUserId_HasViolations() {
        BookingRequest req = createValidRequest();
        req.setUserId(null);

        Set<ConstraintViolation<BookingRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("userId"));
    }

    @Test
    @DisplayName("Null startDate should fail validation")
    void nullStartDate_HasViolations() {
        BookingRequest req = createValidRequest();
        req.setStartDate(null);

        Set<ConstraintViolation<BookingRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("startDate"));
    }

    @Test
    @DisplayName("StartDate in past should violate @FutureOrPresent")
    void pastStartDate_HasViolations() {
        BookingRequest req = createValidRequest();
        req.setStartDate(LocalDate.now().minusDays(2));

        Set<ConstraintViolation<BookingRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("startDate") &&
                v.getMessage().contains("cannot be in the past"));
    }

    @Test
    @DisplayName("Null endDate should fail validation")
    void nullEndDate_HasViolations() {
        BookingRequest req = createValidRequest();
        req.setEndDate(null);

        Set<ConstraintViolation<BookingRequest>> violations = validator.validate(req);
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("endDate"));
    }
}
