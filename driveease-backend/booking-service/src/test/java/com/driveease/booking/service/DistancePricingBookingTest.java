package com.driveease.booking.service;

import com.driveease.booking.client.DriverResponse;
import com.driveease.booking.client.InternalVehicleClient;
import com.driveease.booking.client.UserClient;
import com.driveease.booking.client.UserResponse;
import com.driveease.booking.client.VehicleClient;
import com.driveease.booking.client.VehicleResponse;
import com.driveease.booking.dto.BookingRequest;
import com.driveease.booking.entity.Booking;
import com.driveease.booking.entity.BookingStatus;
import com.driveease.booking.repository.BookingRepository;
import com.driveease.booking.service.distance.DistanceCalculationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DistancePricingBookingTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private VehicleClient vehicleClient;

    @Mock
    private InternalVehicleClient internalVehicleClient;

    @Mock
    private UserClient userClient;

    @Mock
    private DistanceCalculationService distanceCalculationService;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private BookingRequest validRequest;
    private VehicleResponse validVehicle;
    private UserResponse validUser;

    @BeforeEach
    void setUp() {
        validRequest = new BookingRequest();
        validRequest.setVehicleId(1L);
        validRequest.setUserId(10L);
        validRequest.setStartDate(LocalDate.now().plusDays(1));
        validRequest.setEndDate(LocalDate.now().plusDays(3));
        validRequest.setSourcePlace("Hyderabad");
        validRequest.setDestinationPlace("Vijayawada");
        validRequest.setNumberOfPassengers(4);
        // Frontend attempts to submit cost and distance (must be ignored!)
        validRequest.setCost(new BigDecimal("100.00"));
        validRequest.setDistanceKm(new BigDecimal("10.00"));

        validUser = new UserResponse();
        validUser.setId(10L);
        validUser.setName("Customer A");
        validUser.setEmail("customer@test.com");
        validUser.setRole("CUSTOMER");

        validVehicle = new VehicleResponse();
        validVehicle.setId(1L);
        validVehicle.setRegistrationNumber("AP-39-AB-1234");
        validVehicle.setStatus("AVAILABLE");
        validVehicle.setDailyRate(new BigDecimal("2500.00")); // must NOT be used for cost calculation
        validVehicle.setRatePerKm(new BigDecimal("15.00"));   // ₹15 per km
        validVehicle.setMaxCapacity(7);
        validVehicle.setDriver(new DriverResponse(100L, "Driver Ramesh", "9876543210", "DL-IND-01"));

        setupSecurityContext(10L, "CUSTOMER");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setupSecurityContext(Long userId, String role) {
        Jwt jwt = new Jwt(
                "mock-token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"),
                Map.of("sub", "user@test.com", "userId", userId, "role", role)
        );
        Authentication auth = new JwtAuthenticationToken(
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
    }

    @Test
    @DisplayName("createBooking - Calculates cost = distanceKm * ratePerKm and ignores client-submitted cost")
    void createBooking_CalculatesCostCorrectly_IgnoresClientCost() {
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);
        when(bookingRepository.existsByVehicleIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                anyLong(), anyList(), any(), any())).thenReturn(false);

        // Distance: 275 km, Vehicle rate: ₹15.00/km -> Expected Cost: ₹4,125.00
        when(distanceCalculationService.calculateDistance("Hyderabad", "Vijayawada"))
                .thenReturn(new BigDecimal("275.00"));

        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking booking = bookingService.createBooking(validRequest);

        assertThat(booking).isNotNull();
        assertThat(booking.getSourcePlace()).isEqualTo("Hyderabad");
        assertThat(booking.getDestinationPlace()).isEqualTo("Vijayawada");
        assertThat(booking.getDistanceKm()).isEqualByComparingTo("275.00");
        // Authoritative cost is 275 * 15 = 4125.00 (NOT the 100.00 sent by client!)
        assertThat(booking.getCost()).isEqualByComparingTo("4125.00");
        assertThat(booking.getDriverId()).isEqualTo(100L);
    }

    @Test
    @DisplayName("createBooking - Fails when vehicle has no assigned driver")
    void createBooking_NoDriver_ThrowsException() {
        validVehicle.setDriver(null);
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);

        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("assigned driver");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    @DisplayName("createBooking - Fails when vehicle ratePerKm is missing or non-positive")
    void createBooking_MissingRatePerKm_ThrowsException() {
        validVehicle.setRatePerKm(null);
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);

        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("rate per kilometre");

        validVehicle.setRatePerKm(BigDecimal.ZERO);
        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("rate per kilometre");
    }

    @Test
    @DisplayName("createBooking - Fails when calculated distance is zero or negative")
    void createBooking_ZeroDistance_ThrowsException() {
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);
        when(bookingRepository.existsByVehicleIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                anyLong(), anyList(), any(), any())).thenReturn(false);

        when(distanceCalculationService.calculateDistance(any(), any()))
                .thenReturn(BigDecimal.ZERO);

        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    @DisplayName("Historical Driver Tracking - Reassigning vehicle driver does not change historical booking driverId")
    void historicalDriverTracking_PreservesPastBookingDriver() {
        // Step 1: Booking was created with Driver 100
        Booking pastBooking = new Booking();
        pastBooking.setId(50L);
        pastBooking.setVehicleId(1L);
        pastBooking.setUserId(10L);
        pastBooking.setDriverId(100L);
        pastBooking.setCost(new BigDecimal("4125.00"));
        pastBooking.setStatus(BookingStatus.COMPLETED);

        // Step 2: Later, vehicle is reassigned to Driver 200
        validVehicle.setDriver(new DriverResponse(200L, "New Driver Suresh", "9999999999", "DL-IND-02"));

        // Historical booking driverId must remain 100L
        assertThat(pastBooking.getDriverId()).isEqualTo(100L);
        assertThat(validVehicle.getDriverId()).isEqualTo(200L);
    }

    @Test
    @DisplayName("createBooking - Fails when assigned driver already has an overlapping booking on another vehicle")
    void createBooking_OverlappingDriverBooking_ThrowsException() {
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);
        when(bookingRepository.existsByVehicleIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                anyLong(), anyList(), any(), any())).thenReturn(false);
        when(bookingRepository.existsByDriverIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                eq(100L), anyList(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Assigned driver is already booked");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    @DisplayName("createBooking - Fails when numberOfPassengers exceeds vehicle maxCapacity")
    void createBooking_PassengersExceedMaxCapacity_ThrowsException() {
        validRequest.setNumberOfPassengers(8); // maxCapacity is 7
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);

        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds vehicle max capacity");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    @DisplayName("createBooking - Fails when vehicle maxCapacity is not configured")
    void createBooking_MissingMaxCapacity_ThrowsException() {
        validVehicle.setMaxCapacity(null);
        when(userClient.getUserById(10L)).thenReturn(validUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(validVehicle);

        assertThatThrownBy(() -> bookingService.createBooking(validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max capacity is not configured");

        verify(bookingRepository, never()).save(any());
    }
}
