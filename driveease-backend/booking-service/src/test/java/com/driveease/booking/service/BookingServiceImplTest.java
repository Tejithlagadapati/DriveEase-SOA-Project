package com.driveease.booking.service;

import com.driveease.booking.client.InternalVehicleClient;
import com.driveease.booking.client.UserClient;
import com.driveease.booking.client.UserResponse;
import com.driveease.booking.client.VehicleClient;
import com.driveease.booking.client.VehicleResponse;
import com.driveease.booking.dto.BookingRequest;
import com.driveease.booking.entity.Booking;
import com.driveease.booking.entity.BookingStatus;
import com.driveease.booking.repository.BookingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private VehicleClient vehicleClient;

    @Mock
    private InternalVehicleClient internalVehicleClient;

    @Mock
    private UserClient userClient;

    @Mock
    private com.driveease.booking.service.distance.DistanceCalculationService distanceCalculationService;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private Booking sampleBooking;
    private BookingRequest sampleRequest;
    private UserResponse sampleUser;
    private VehicleResponse sampleVehicle;

    @BeforeEach
    void setUp() {
        sampleBooking = new Booking();
        sampleBooking.setId(100L);
        sampleBooking.setVehicleId(1L);
        sampleBooking.setUserId(10L);
        sampleBooking.setStartDate(LocalDate.now().plusDays(1));
        sampleBooking.setEndDate(LocalDate.now().plusDays(5));
        sampleBooking.setStatus(BookingStatus.PENDING);

        sampleRequest = new BookingRequest();
        sampleRequest.setVehicleId(1L);
        sampleRequest.setUserId(10L);
        sampleRequest.setStartDate(LocalDate.now().plusDays(1));
        sampleRequest.setEndDate(LocalDate.now().plusDays(5));
        sampleRequest.setSourcePlace("Hyderabad");
        sampleRequest.setDestinationPlace("Bangalore");
        sampleRequest.setNumberOfPassengers(4);

        sampleUser = new UserResponse();
        sampleUser.setId(10L);
        sampleUser.setName("John Customer");
        sampleUser.setEmail("john@driveease.com");
        sampleUser.setRole("CUSTOMER");

        sampleVehicle = new VehicleResponse();
        sampleVehicle.setId(1L);
        sampleVehicle.setRegistrationNumber("KA-01-AB-1234");
        sampleVehicle.setStatus("AVAILABLE");
        sampleVehicle.setDailyRate(new BigDecimal("80.00"));
        sampleVehicle.setRatePerKm(new BigDecimal("15.00"));
        sampleVehicle.setMaxCapacity(7);
        sampleVehicle.setDriver(new com.driveease.booking.client.DriverResponse(10L, "Driver Ramesh", "9876543210", "DL12345"));

        lenient().when(distanceCalculationService.calculateDistance(any(), any()))
                .thenReturn(new BigDecimal("500.00"));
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
        JwtAuthenticationToken auth = new JwtAuthenticationToken(
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
    }

    // ==========================================
    // 1. Date Validation
    // ==========================================

    @Test
    @DisplayName("Should throw IllegalArgumentException when end date is before start date")
    void createBooking_EndDateBeforeStartDate_ThrowsIllegalArgumentException() {
        sampleRequest.setStartDate(LocalDate.now().plusDays(5));
        sampleRequest.setEndDate(LocalDate.now().plusDays(2));

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("End date cannot be before start date");

        verifyNoInteractions(userClient, vehicleClient, bookingRepository);
    }

    // ==========================================
    // 2. Customer Access Restrictions & Admin Access on Creation
    // ==========================================

    @Test
    @DisplayName("Customer cannot create booking for a different user")
    void createBooking_CustomerCreatingForDifferentUser_ThrowsAccessDeniedException() {
        setupSecurityContext(999L, "CUSTOMER"); // Logged in as 999, requesting for 10

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You can only create bookings for yourself");

        verifyNoInteractions(userClient, vehicleClient, bookingRepository);
    }

    @Test
    @DisplayName("Admin can create booking for any user")
    void createBooking_AdminCreatingForAnyUser_Success() {
        setupSecurityContext(1L, "ADMIN"); // Admin user creating for userId 10

        when(userClient.getUserById(10L)).thenReturn(sampleUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(sampleVehicle);
        when(bookingRepository.existsByVehicleIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                eq(1L), anyList(), any(LocalDate.class), any(LocalDate.class))).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setId(200L);
            return b;
        });

        Booking result = bookingService.createBooking(sampleRequest);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(200L);
        assertThat(result.getUserId()).isEqualTo(10L);
        verify(userClient).getUserById(10L);
        verify(vehicleClient).getVehicleById(1L);
        verify(bookingRepository).save(any(Booking.class));
    }

    // ==========================================
    // 3. User & Vehicle Verification Failures
    // ==========================================

    @Test
    @DisplayName("Should throw IllegalStateException when user does not exist or client fails")
    void createBooking_UserNotFound_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");

        when(userClient.getUserById(10L)).thenThrow(new RuntimeException("User Service Down"));

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("User does not exist or could not be verified");

        verifyNoInteractions(vehicleClient);
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    @DisplayName("Should throw IllegalStateException when vehicle does not exist or client fails")
    void createBooking_VehicleNotFound_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        when(userClient.getUserById(10L)).thenReturn(sampleUser);
        when(vehicleClient.getVehicleById(1L)).thenThrow(new RuntimeException("Vehicle not found"));

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Vehicle does not exist or could not be verified");

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    // ==========================================
    // 4. Vehicle Availability Checks (Maintenance / Inactive)
    // ==========================================

    @Test
    @DisplayName("Should throw IllegalStateException when vehicle is under MAINTENANCE")
    void createBooking_VehicleUnderMaintenance_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleVehicle.setStatus("MAINTENANCE");

        when(userClient.getUserById(10L)).thenReturn(sampleUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(sampleVehicle);

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Vehicle is not available for booking");

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    @DisplayName("Should throw IllegalStateException when vehicle is INACTIVE")
    void createBooking_VehicleInactive_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleVehicle.setStatus("INACTIVE");

        when(userClient.getUserById(10L)).thenReturn(sampleUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(sampleVehicle);

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Vehicle is not available for booking");

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    // ==========================================
    // 5. Overlapping Booking Prevention & Non-Overlapping Bookings
    // ==========================================

    @Test
    @DisplayName("Should prevent booking when overlapping active booking exists")
    void createBooking_OverlappingBooking_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        when(userClient.getUserById(10L)).thenReturn(sampleUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(sampleVehicle);
        when(bookingRepository.existsByVehicleIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                eq(1L),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.ACTIVE)),
                eq(sampleRequest.getEndDate()),
                eq(sampleRequest.getStartDate())
        )).thenReturn(true);

        assertThatThrownBy(() -> bookingService.createBooking(sampleRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Vehicle is already booked for the selected dates");

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    @DisplayName("Should allow booking when no overlapping active booking exists")
    void createBooking_NoOverlap_Success() {
        setupSecurityContext(10L, "CUSTOMER");
        when(userClient.getUserById(10L)).thenReturn(sampleUser);
        when(vehicleClient.getVehicleById(1L)).thenReturn(sampleVehicle);
        when(bookingRepository.existsByVehicleIdAndStatusInAndStartDateLessThanAndEndDateGreaterThan(
                eq(1L),
                eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.ACTIVE)),
                eq(sampleRequest.getEndDate()),
                eq(sampleRequest.getStartDate())
        )).thenReturn(false);

        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setId(101L);
            return b;
        });

        Booking created = bookingService.createBooking(sampleRequest);

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(101L);
        assertThat(created.getVehicleId()).isEqualTo(1L);
        assertThat(created.getUserId()).isEqualTo(10L);
        verify(bookingRepository).save(any(Booking.class));
    }

    // ==========================================
    // 6. Booking Retrieval (Admin vs Customer)
    // ==========================================

    @Test
    @DisplayName("Admin getAllBookings should return all bookings in system")
    void getAllBookings_Admin_ReturnsAll() {
        setupSecurityContext(1L, "ADMIN");
        when(bookingRepository.findAll()).thenReturn(List.of(sampleBooking));

        List<Booking> result = bookingService.getAllBookings();

        assertThat(result).hasSize(1);
        verify(bookingRepository).findAll();
        verify(bookingRepository, never()).findByUserId(anyLong());
    }

    @Test
    @DisplayName("Customer getAllBookings should return only own bookings")
    void getAllBookings_Customer_ReturnsOnlyOwn() {
        setupSecurityContext(10L, "CUSTOMER");
        when(bookingRepository.findByUserId(10L)).thenReturn(List.of(sampleBooking));

        List<Booking> result = bookingService.getAllBookings();

        assertThat(result).hasSize(1);
        verify(bookingRepository).findByUserId(10L);
        verify(bookingRepository, never()).findAll();
    }

    @Test
    @DisplayName("Admin can get any booking by ID")
    void getBookingById_Admin_ReturnsBooking() {
        setupSecurityContext(1L, "ADMIN");
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        Booking result = bookingService.getBookingById(100L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(100L);
    }

    @Test
    @DisplayName("Customer can get own booking by ID")
    void getBookingById_CustomerOwn_Success() {
        setupSecurityContext(10L, "CUSTOMER");
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        Booking result = bookingService.getBookingById(100L);

        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Customer cannot get another customer's booking by ID")
    void getBookingById_CustomerOther_ThrowsAccessDeniedException() {
        setupSecurityContext(999L, "CUSTOMER"); // Logged in as 999, booking belongs to 10
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        assertThatThrownBy(() -> bookingService.getBookingById(100L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not authorized to access this booking");
    }

    @Test
    @DisplayName("Should throw RuntimeException when booking ID not found")
    void getBookingById_NotFound_ThrowsRuntimeException() {
        when(bookingRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.getBookingById(999L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Booking not found with id: 999");
    }

    // ==========================================
    // 7. Status Transitions (Admin Operation)
    // ==========================================

    @Test
    @DisplayName("updateBookingStatus to same status should be a no-op")
    void updateBookingStatus_SameStatus_NoOp() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        Booking result = bookingService.updateBookingStatus(100L, BookingStatus.CONFIRMED);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verifyNoInteractions(internalVehicleClient);
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    @DisplayName("updateBookingStatus: PENDING -> CONFIRMED should set vehicle RESERVED")
    void updateBookingStatus_PendingToConfirmed_Success() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.PENDING);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking result = bookingService.updateBookingStatus(100L, BookingStatus.CONFIRMED);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(internalVehicleClient).updateVehicleStatus(1L, "RESERVED");
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("updateBookingStatus: CONFIRMED -> ACTIVE should set vehicle RENTED")
    void updateBookingStatus_ConfirmedToActive_Success() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking result = bookingService.updateBookingStatus(100L, BookingStatus.ACTIVE);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.ACTIVE);
        verify(internalVehicleClient).updateVehicleStatus(1L, "RENTED");
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("updateBookingStatus: ACTIVE -> COMPLETED should set vehicle AVAILABLE")
    void updateBookingStatus_ActiveToCompleted_Success() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.ACTIVE);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking result = bookingService.updateBookingStatus(100L, BookingStatus.COMPLETED);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.COMPLETED);
        verify(internalVehicleClient).updateVehicleStatus(1L, "AVAILABLE");
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("updateBookingStatus: PENDING -> CANCELLED should set vehicle AVAILABLE")
    void updateBookingStatus_PendingToCancelled_Success() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.PENDING);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking result = bookingService.updateBookingStatus(100L, BookingStatus.CANCELLED);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(internalVehicleClient).updateVehicleStatus(1L, "AVAILABLE");
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("updateBookingStatus: CONFIRMED -> CANCELLED should set vehicle AVAILABLE")
    void updateBookingStatus_ConfirmedToCancelled_Success() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking result = bookingService.updateBookingStatus(100L, BookingStatus.CANCELLED);

        assertThat(result.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(internalVehicleClient).updateVehicleStatus(1L, "AVAILABLE");
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("updateBookingStatus: Invalid transition (COMPLETED -> ACTIVE) should throw IllegalStateException")
    void updateBookingStatus_InvalidTransition_ThrowsIllegalStateException() {
        setupSecurityContext(1L, "ADMIN");
        sampleBooking.setStatus(BookingStatus.COMPLETED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        assertThatThrownBy(() -> bookingService.updateBookingStatus(100L, BookingStatus.ACTIVE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid booking status transition: COMPLETED → ACTIVE");

        verifyNoInteractions(internalVehicleClient);
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    // ==========================================
    // 8. Booking Cancellation (Customer / Admin)
    // ==========================================

    @Test
    @DisplayName("cancelBooking: should cancel PENDING booking and set vehicle AVAILABLE when no other active booking")
    void cancelBooking_Pending_NoOtherActive_SetsVehicleAvailable() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.PENDING);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.existsByVehicleIdAndIdNotAndStatusIn(eq(1L), eq(100L), anyList())).thenReturn(false);

        Booking cancelled = bookingService.cancelBooking(100L);

        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(bookingRepository).save(sampleBooking);
        verify(internalVehicleClient).updateVehicleStatus(1L, "AVAILABLE");
    }

    @Test
    @DisplayName("cancelBooking: should cancel CONFIRMED booking and NOT set vehicle AVAILABLE if other active booking exists")
    void cancelBooking_Confirmed_HasOtherActive_VehicleNotSetAvailable() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.existsByVehicleIdAndIdNotAndStatusIn(eq(1L), eq(100L), anyList())).thenReturn(true);

        Booking cancelled = bookingService.cancelBooking(100L);

        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(bookingRepository).save(sampleBooking);
        verify(internalVehicleClient, never()).updateVehicleStatus(anyLong(), anyString());
    }

    @Test
    @DisplayName("cancelBooking: should throw IllegalStateException when cancelling from ACTIVE status")
    void cancelBooking_FromActive_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.ACTIVE);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        assertThatThrownBy(() -> bookingService.cancelBooking(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Booking cannot be cancelled from status: ACTIVE");

        verifyNoInteractions(internalVehicleClient);
    }

    @Test
    @DisplayName("cancelBooking: should throw IllegalStateException when cancelling from COMPLETED status")
    void cancelBooking_FromCompleted_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.COMPLETED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        assertThatThrownBy(() -> bookingService.cancelBooking(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Booking cannot be cancelled from status: COMPLETED");

        verifyNoInteractions(internalVehicleClient);
    }

    // ==========================================
    // 9. Booking Return (Customer / Admin)
    // ==========================================

    @Test
    @DisplayName("returnBooking: should return vehicle and complete booking when status is ACTIVE")
    void returnBooking_FromActive_Success() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.ACTIVE);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking returned = bookingService.returnBooking(100L);

        assertThat(returned.getStatus()).isEqualTo(BookingStatus.COMPLETED);
        verify(internalVehicleClient).updateVehicleStatus(1L, "AVAILABLE");
        verify(bookingRepository).save(sampleBooking);
    }

    @Test
    @DisplayName("returnBooking: should throw IllegalStateException when returning non-ACTIVE booking (e.g. PENDING)")
    void returnBooking_FromPending_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.PENDING);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        assertThatThrownBy(() -> bookingService.returnBooking(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Booking cannot be returned from status: PENDING");

        verifyNoInteractions(internalVehicleClient);
    }

    @Test
    @DisplayName("returnBooking: should throw IllegalStateException when returning CONFIRMED booking")
    void returnBooking_FromConfirmed_ThrowsIllegalStateException() {
        setupSecurityContext(10L, "CUSTOMER");
        sampleBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(100L)).thenReturn(Optional.of(sampleBooking));

        assertThatThrownBy(() -> bookingService.returnBooking(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Booking cannot be returned from status: CONFIRMED");

        verifyNoInteractions(internalVehicleClient);
    }
}
