package com.driveease.booking.controller;

import com.driveease.booking.dto.TripTrackingRequest;
import com.driveease.booking.entity.TripStage;
import com.driveease.booking.entity.TripTracking;
import com.driveease.booking.exception.GlobalExceptionHandler;
import com.driveease.booking.service.TripTrackingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TripTrackingControllerTest {

    private MockMvc mockMvc;

    @Mock
    private TripTrackingService tripTrackingService;

    @InjectMocks
    private TripTrackingController tripTrackingController;

    private ObjectMapper objectMapper;
    private TripTracking sampleTracking;
    private TripTrackingRequest sampleRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(tripTrackingController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleTracking = new TripTracking();
        sampleTracking.setId(1L);
        sampleTracking.setBookingId(100L);
        sampleTracking.setTripStage(TripStage.EN_ROUTE);
        sampleTracking.setLatitude(new BigDecimal("17.3850440"));
        sampleTracking.setLongitude(new BigDecimal("78.4866710"));
        sampleTracking.setCurrentLocation("NH65 Highway");
        sampleTracking.setNotes("Smooth traffic");
        sampleTracking.setUpdatedAt(LocalDateTime.now());

        sampleRequest = new TripTrackingRequest();
        sampleRequest.setTripStage(TripStage.EN_ROUTE);
        sampleRequest.setLatitude(new BigDecimal("17.3850440"));
        sampleRequest.setLongitude(new BigDecimal("78.4866710"));
        sampleRequest.setCurrentLocation("NH65 Highway");
        sampleRequest.setNotes("Smooth traffic");
    }

    @Test
    @DisplayName("PATCH /api/bookings/{id}/tracking - should return 200 OK with updated tracking")
    void updateTripTracking_Success() throws Exception {
        when(tripTrackingService.updateTripTracking(eq(100L), any(TripTrackingRequest.class)))
                .thenReturn(sampleTracking);

        mockMvc.perform(patch("/api/bookings/100/tracking")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId", is(100)))
                .andExpect(jsonPath("$.tripStage", is("EN_ROUTE")))
                .andExpect(jsonPath("$.currentLocation", is("NH65 Highway")));

        verify(tripTrackingService).updateTripTracking(eq(100L), any(TripTrackingRequest.class));
    }

    @Test
    @DisplayName("PATCH /api/bookings/{id}/tracking - should return 400 Bad Request when tripStage is missing")
    void updateTripTracking_MissingStage_Returns400() throws Exception {
        TripTrackingRequest invalid = new TripTrackingRequest();
        invalid.setCurrentLocation("Somewhere");

        mockMvc.perform(patch("/api/bookings/100/tracking")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.tripStage").exists());

        verifyNoInteractions(tripTrackingService);
    }

    @Test
    @DisplayName("GET /api/bookings/{id}/tracking - should return 200 OK with current tracking")
    void getTripTracking_Success() throws Exception {
        when(tripTrackingService.getTripTracking(100L)).thenReturn(sampleTracking);

        mockMvc.perform(get("/api/bookings/100/tracking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId", is(100)))
                .andExpect(jsonPath("$.tripStage", is("EN_ROUTE")))
                .andExpect(jsonPath("$.currentLocation", is("NH65 Highway")));

        verify(tripTrackingService).getTripTracking(100L);
    }

    @Test
    @DisplayName("GET /api/bookings/{id}/tracking - should return 409 Conflict when tracking not yet initialized")
    void getTripTracking_NotAvailable_Returns409() throws Exception {
        when(tripTrackingService.getTripTracking(100L))
                .thenThrow(new IllegalStateException("Trip tracking is not available yet for booking: 100"));

        mockMvc.perform(get("/api/bookings/100/tracking"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("Trip tracking is not available yet for booking: 100")));
    }
}
