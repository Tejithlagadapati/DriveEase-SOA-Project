package com.driveease.vehicle.controller;

import com.driveease.vehicle.dto.VehicleRequest;
import com.driveease.vehicle.entity.Vehicle;
import com.driveease.vehicle.entity.VehicleStatus;
import com.driveease.vehicle.exception.GlobalExceptionHandler;
import com.driveease.vehicle.exception.VehicleNotFoundException;
import com.driveease.vehicle.service.VehicleService;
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
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    private MockMvc mockMvc;

    @Mock
    private VehicleService vehicleService;

    @InjectMocks
    private VehicleController vehicleController;

    private ObjectMapper objectMapper;
    private Vehicle sampleVehicle;
    private VehicleRequest sampleRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(vehicleController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleVehicle = new Vehicle();
        sampleVehicle.setId(1L);
        sampleVehicle.setRegistrationNumber("KA-01-AB-1234");
        sampleVehicle.setBrand("Toyota");
        sampleVehicle.setModel("Camry");
        sampleVehicle.setVehicleType("Sedan");
        sampleVehicle.setYear(2023);
        sampleVehicle.setDailyRate(new BigDecimal("75.00"));
        sampleVehicle.setStatus(VehicleStatus.AVAILABLE);

        sampleRequest = new VehicleRequest();
        sampleRequest.setRegistrationNumber("KA-01-AB-1234");
        sampleRequest.setBrand("Toyota");
        sampleRequest.setModel("Camry");
        sampleRequest.setVehicleType("Sedan");
        sampleRequest.setYear(2023);
        sampleRequest.setDailyRate(new BigDecimal("75.00"));
    }

    @Test
    @DisplayName("POST /api/vehicles - should create vehicle and return 201 Created")
    void createVehicle_Success() throws Exception {
        when(vehicleService.createVehicle(any(VehicleRequest.class))).thenReturn(sampleVehicle);

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.registrationNumber", is("KA-01-AB-1234")))
                .andExpect(jsonPath("$.brand", is("Toyota")))
                .andExpect(jsonPath("$.status", is("AVAILABLE")));

        verify(vehicleService).createVehicle(any(VehicleRequest.class));
    }

    @Test
    @DisplayName("GET /api/vehicles - should return 200 OK with all vehicles")
    void getAllVehicles_Success() throws Exception {
        when(vehicleService.getAllVehicles()).thenReturn(List.of(sampleVehicle));

        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].brand", is("Toyota")));

        verify(vehicleService).getAllVehicles();
    }

    @Test
    @DisplayName("GET /api/vehicles/{id} - should return 200 OK when vehicle exists")
    void getVehicleById_Success() throws Exception {
        when(vehicleService.getVehicleById(1L)).thenReturn(sampleVehicle);

        mockMvc.perform(get("/api/vehicles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.registrationNumber", is("KA-01-AB-1234")));

        verify(vehicleService).getVehicleById(1L);
    }

    @Test
    @DisplayName("GET /api/vehicles/{id} - should return 404 Not Found when vehicle does not exist")
    void getVehicleById_NotFound() throws Exception {
        when(vehicleService.getVehicleById(99L))
                .thenThrow(new VehicleNotFoundException("Vehicle not found with id: 99"));

        mockMvc.perform(get("/api/vehicles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Vehicle not found with id: 99")))
                .andExpect(jsonPath("$.timestamp").exists());

        verify(vehicleService).getVehicleById(99L);
    }

    @Test
    @DisplayName("PUT /api/vehicles/{id} - should return 200 OK with updated vehicle")
    void updateVehicle_Success() throws Exception {
        when(vehicleService.updateVehicle(eq(1L), any(VehicleRequest.class))).thenReturn(sampleVehicle);

        mockMvc.perform(put("/api/vehicles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)));

        verify(vehicleService).updateVehicle(eq(1L), any(VehicleRequest.class));
    }

    @Test
    @DisplayName("DELETE /api/vehicles/{id} - should return 204 No Content")
    void deleteVehicle_Success() throws Exception {
        doNothing().when(vehicleService).deleteVehicle(1L);

        mockMvc.perform(delete("/api/vehicles/1"))
                .andExpect(status().isNoContent());

        verify(vehicleService).deleteVehicle(1L);
    }

    @Test
    @DisplayName("GET /api/vehicles/available - should return 200 OK with available vehicles")
    void getAvailableVehicles_Success() throws Exception {
        when(vehicleService.getAvailableVehicles()).thenReturn(List.of(sampleVehicle));

        mockMvc.perform(get("/api/vehicles/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status", is("AVAILABLE")));

        verify(vehicleService).getAvailableVehicles();
    }

    @Test
    @DisplayName("PATCH /api/vehicles/{id}/status - should return 200 OK with updated status")
    void updateStatus_Success() throws Exception {
        sampleVehicle.setStatus(VehicleStatus.RESERVED);
        when(vehicleService.updateStatus(1L, "RESERVED")).thenReturn(sampleVehicle);

        mockMvc.perform(patch("/api/vehicles/1/status")
                        .param("status", "RESERVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RESERVED")));

        verify(vehicleService).updateStatus(1L, "RESERVED");
    }

    @Test
    @DisplayName("PATCH /api/vehicles/{id}/status - should return 400 Bad Request on invalid status")
    void updateStatus_InvalidStatus_Returns400() throws Exception {
        when(vehicleService.updateStatus(1L, "INVALID"))
                .thenThrow(new IllegalArgumentException("Invalid vehicle status: INVALID"));

        mockMvc.perform(patch("/api/vehicles/1/status")
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Invalid vehicle status: INVALID")));
    }

    @Test
    @DisplayName("PATCH /api/vehicles/{id}/status - should return 409 Conflict on illegal transition")
    void updateStatus_IllegalTransition_Returns409() throws Exception {
        when(vehicleService.updateStatus(1L, "RENTED"))
                .thenThrow(new IllegalStateException("Invalid vehicle status transition: AVAILABLE → RENTED"));

        mockMvc.perform(patch("/api/vehicles/1/status")
                        .param("status", "RENTED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("Invalid vehicle status transition")));
    }

    @Test
    @DisplayName("PATCH /api/vehicles/internal/{id}/status - should invoke service and return vehicle")
    void updateInternalStatus_Success() throws Exception {
        when(vehicleService.updateStatus(1L, "RESERVED")).thenReturn(sampleVehicle);

        mockMvc.perform(patch("/api/vehicles/internal/1/status")
                        .param("status", "RESERVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)));

        verify(vehicleService).updateStatus(1L, "RESERVED");
    }
}
