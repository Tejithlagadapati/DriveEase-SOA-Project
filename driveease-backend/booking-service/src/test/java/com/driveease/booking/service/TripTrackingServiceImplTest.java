package com.driveease.booking.service;

import com.driveease.booking.dto.TripTrackingRequest;
import com.driveease.booking.entity.Booking;
import com.driveease.booking.entity.BookingStatus;
import com.driveease.booking.entity.TripStage;
import com.driveease.booking.entity.TripTracking;
import com.driveease.booking.repository.TripTrackingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripTrackingServiceImplTest {

    @Mock
    private TripTrackingRepository tripTrackingRepository;

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private TripTrackingServiceImpl tripTrackingService;

    private Booking activeBooking;
    private TripTrackingRequest request;

    @BeforeEach
    void setUp() {
        activeBooking = new Booking();
        activeBooking.setId(100L);
        activeBooking.setUserId(10L);
        activeBooking.setStatus(BookingStatus.ACTIVE);

        request = new TripTrackingRequest();
        request.setTripStage(TripStage.EN_ROUTE);
        request.setLatitude(new BigDecimal("17.3850440"));
        request.setLongitude(new BigDecimal("78.4866710"));
        request.setCurrentLocation("Outer Ring Road, Hyderabad");
        request.setNotes("On schedule");
    }

    @Test
    @DisplayName("updateTripTracking - creates new tracking record when none exists for ACTIVE booking")
    void updateTripTracking_CreatesNew_Success() {
        when(bookingService.getBookingById(100L)).thenReturn(activeBooking);
        when(tripTrackingRepository.findByBookingId(100L)).thenReturn(Optional.empty());
        when(tripTrackingRepository.save(any(TripTracking.class))).thenAnswer(inv -> inv.getArgument(0));

        TripTracking result = tripTrackingService.updateTripTracking(100L, request);

        assertThat(result.getBookingId()).isEqualTo(100L);
        assertThat(result.getTripStage()).isEqualTo(TripStage.EN_ROUTE);
        assertThat(result.getCurrentLocation()).isEqualTo("Outer Ring Road, Hyderabad");
        assertThat(result.getLatitude()).isEqualByComparingTo("17.3850440");
        assertThat(result.getLongitude()).isEqualByComparingTo("78.4866710");
        assertThat(result.getNotes()).isEqualTo("On schedule");
        verify(tripTrackingRepository).save(any(TripTracking.class));
    }

    @Test
    @DisplayName("updateTripTracking - updates existing tracking record for CONFIRMED booking")
    void updateTripTracking_UpdatesExisting_ConfirmedBooking() {
        activeBooking.setStatus(BookingStatus.CONFIRMED);
        TripTracking existing = new TripTracking();
        existing.setId(5L);
        existing.setBookingId(100L);
        existing.setTripStage(TripStage.DISPATCHED);

        when(bookingService.getBookingById(100L)).thenReturn(activeBooking);
        when(tripTrackingRepository.findByBookingId(100L)).thenReturn(Optional.of(existing));
        when(tripTrackingRepository.save(any(TripTracking.class))).thenAnswer(inv -> inv.getArgument(0));

        request.setTripStage(TripStage.ARRIVED);
        request.setCurrentLocation("Pickup Gate 2");

        TripTracking result = tripTrackingService.updateTripTracking(100L, request);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getTripStage()).isEqualTo(TripStage.ARRIVED);
        assertThat(result.getCurrentLocation()).isEqualTo("Pickup Gate 2");
        verify(tripTrackingRepository).save(existing);
    }

    @Test
    @DisplayName("updateTripTracking - rejects PENDING, COMPLETED, or CANCELLED bookings")
    void updateTripTracking_InvalidBookingStatus_ThrowsIllegalState() {
        activeBooking.setStatus(BookingStatus.PENDING);
        when(bookingService.getBookingById(100L)).thenReturn(activeBooking);

        assertThatThrownBy(() -> tripTrackingService.updateTripTracking(100L, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CONFIRMED or ACTIVE");

        verify(tripTrackingRepository, never()).save(any());
    }

    @Test
    @DisplayName("getTripTracking - returns tracking when booking is accessible and tracking exists")
    void getTripTracking_Success() {
        TripTracking existing = new TripTracking();
        existing.setId(5L);
        existing.setBookingId(100L);
        existing.setTripStage(TripStage.EN_ROUTE);

        when(bookingService.getBookingById(100L)).thenReturn(activeBooking);
        when(tripTrackingRepository.findByBookingId(100L)).thenReturn(Optional.of(existing));

        TripTracking result = tripTrackingService.getTripTracking(100L);

        assertThat(result.getBookingId()).isEqualTo(100L);
        assertThat(result.getTripStage()).isEqualTo(TripStage.EN_ROUTE);
        verify(bookingService).getBookingById(100L);
    }

    @Test
    @DisplayName("getTripTracking - throws IllegalStateException when tracking not yet initialized")
    void getTripTracking_NotFound_ThrowsIllegalState() {
        when(bookingService.getBookingById(100L)).thenReturn(activeBooking);
        when(tripTrackingRepository.findByBookingId(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tripTrackingService.getTripTracking(100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not available yet");
    }
}
