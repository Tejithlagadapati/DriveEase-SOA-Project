package com.driveease.booking.controller;

import com.driveease.booking.dto.BookingRequest;
import com.driveease.booking.entity.Booking;
import com.driveease.booking.entity.BookingStatus;
import com.driveease.booking.exception.GlobalExceptionHandler;
import com.driveease.booking.service.BookingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BookingControllerTest {

    private MockMvc mockMvc;

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private BookingController bookingController;

    private ObjectMapper objectMapper;
    private Booking sampleBooking;
    private BookingRequest sampleRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(bookingController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleBooking = new Booking();
        sampleBooking.setId(100L);
        sampleBooking.setVehicleId(1L);
        sampleBooking.setUserId(10L);
        sampleBooking.setStartDate(LocalDate.now().plusDays(1));
        sampleBooking.setEndDate(LocalDate.now().plusDays(5));
        sampleBooking.setStatus(BookingStatus.PENDING);
        sampleBooking.setSourcePlace("Hyderabad");
        sampleBooking.setDestinationPlace("Bangalore");
        sampleBooking.setDistanceKm(new java.math.BigDecimal("569.50"));
        sampleBooking.setCost(new java.math.BigDecimal("8542.50"));
        sampleBooking.setDriverId(10L);
        sampleBooking.setNumberOfPassengers(4);

        sampleRequest = new BookingRequest();
        sampleRequest.setVehicleId(1L);
        sampleRequest.setUserId(10L);
        sampleRequest.setStartDate(LocalDate.now().plusDays(1));
        sampleRequest.setEndDate(LocalDate.now().plusDays(5));
        sampleRequest.setSourcePlace("Hyderabad");
        sampleRequest.setDestinationPlace("Bangalore");
        sampleRequest.setNumberOfPassengers(4);
    }

    @Test
    @DisplayName("POST /api/bookings - should return 201 Created on valid booking creation")
    void createBooking_Success() throws Exception {
        when(bookingService.createBooking(any(BookingRequest.class))).thenReturn(sampleBooking);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(100)))
                .andExpect(jsonPath("$.vehicleId", is(1)))
                .andExpect(jsonPath("$.userId", is(10)))
                .andExpect(jsonPath("$.status", is("PENDING")));

        verify(bookingService).createBooking(any(BookingRequest.class));
    }

    @Test
    @DisplayName("POST /api/bookings - should return 400 Bad Request on invalid request body")
    void createBooking_InvalidBody_Returns400() throws Exception {
        BookingRequest invalidRequest = new BookingRequest(); // Missing vehicleId, userId, dates

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.vehicleId").exists())
                .andExpect(jsonPath("$.userId").exists());

        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("POST /api/bookings - should return 400 Bad Request when dates are illegal")
    void createBooking_IllegalArgument_Returns400() throws Exception {
        when(bookingService.createBooking(any(BookingRequest.class)))
                .thenThrow(new IllegalArgumentException("End date cannot be before start date"));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("End date cannot be before start date")));
    }

    @Test
    @DisplayName("POST /api/bookings - should return 409 Conflict when vehicle is already booked")
    void createBooking_Conflict_Returns409() throws Exception {
        when(bookingService.createBooking(any(BookingRequest.class)))
                .thenThrow(new IllegalStateException("Vehicle is already booked for the selected dates"));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("Vehicle is already booked for the selected dates")));
    }

    @Test
    @DisplayName("GET /api/bookings - should return 200 OK with list of bookings")
    void getAllBookings_Success() throws Exception {
        when(bookingService.getAllBookings()).thenReturn(List.of(sampleBooking));

        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(100)));

        verify(bookingService).getAllBookings();
    }

    @Test
    @DisplayName("GET /api/bookings/{id} - should return 200 OK when booking exists")
    void getBookingById_Success() throws Exception {
        when(bookingService.getBookingById(100L)).thenReturn(sampleBooking);

        mockMvc.perform(get("/api/bookings/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(100)))
                .andExpect(jsonPath("$.userId", is(10)));

        verify(bookingService).getBookingById(100L);
    }

    @Test
    @DisplayName("PATCH /api/bookings/{id}/status - should return 200 OK with updated booking")
    void updateBookingStatus_Success() throws Exception {
        sampleBooking.setStatus(BookingStatus.CONFIRMED);
        when(bookingService.updateBookingStatus(eq(100L), eq(BookingStatus.CONFIRMED))).thenReturn(sampleBooking);

        mockMvc.perform(patch("/api/bookings/100/status")
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CONFIRMED")));

        verify(bookingService).updateBookingStatus(100L, BookingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("POST /api/bookings/{id}/cancel - should return 200 OK with cancelled booking")
    void cancelBooking_Success() throws Exception {
        sampleBooking.setStatus(BookingStatus.CANCELLED);
        when(bookingService.cancelBooking(100L)).thenReturn(sampleBooking);

        mockMvc.perform(post("/api/bookings/100/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        verify(bookingService).cancelBooking(100L);
    }

    @Test
    @DisplayName("POST /api/bookings/{id}/return - should return 200 OK with completed booking")
    void returnBooking_Success() throws Exception {
        sampleBooking.setStatus(BookingStatus.COMPLETED);
        when(bookingService.returnBooking(100L)).thenReturn(sampleBooking);

        mockMvc.perform(post("/api/bookings/100/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("COMPLETED")));

        verify(bookingService).returnBooking(100L);
    }
}
