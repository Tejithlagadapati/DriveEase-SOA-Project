package com.driveease.vehicle.controller;

import com.driveease.vehicle.entity.Vehicle;
import com.driveease.vehicle.entity.VehicleStatus;
import com.driveease.vehicle.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InternalVehicleControllerTest {

    private static final String VALID_KEY = "DriveEaseInternalSecret123";
    private static final String INVALID_KEY = "WrongSecretKey";

    private MockMvc mockMvc;

    @Mock
    private VehicleService vehicleService;

    private InternalVehicleController internalVehicleController;
    private Vehicle sampleVehicle;

    @BeforeEach
    void setUp() {
        internalVehicleController = new InternalVehicleController(vehicleService, VALID_KEY);
        mockMvc = MockMvcBuilders
                .standaloneSetup(internalVehicleController)
                .build();

        sampleVehicle = new Vehicle();
        sampleVehicle.setId(1L);
        sampleVehicle.setStatus(VehicleStatus.RESERVED);
    }

    @Test
    @DisplayName("PATCH /api/internal/vehicles/{id}/status - valid key updates status and returns vehicle")
    void updateStatus_ValidKey_Success() throws Exception {
        when(vehicleService.updateStatus(1L, "RESERVED")).thenReturn(sampleVehicle);

        mockMvc.perform(patch("/api/internal/vehicles/1/status")
                        .header("X-Internal-Service-Key", VALID_KEY)
                        .param("status", "RESERVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.status", is("RESERVED")));

        verify(vehicleService).updateStatus(1L, "RESERVED");
    }

    @Test
    @DisplayName("PATCH /api/internal/vehicles/{id}/status - invalid key returns 403 Forbidden")
    void updateStatus_InvalidKey_Returns403() throws Exception {
        mockMvc.perform(patch("/api/internal/vehicles/1/status")
                        .header("X-Internal-Service-Key", INVALID_KEY)
                        .param("status", "RESERVED"))
                .andExpect(status().isForbidden());

        verify(vehicleService, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    @DisplayName("PATCH /api/internal/vehicles/{id}/status - missing key header returns 400 Bad Request")
    void updateStatus_MissingKey_Returns400() throws Exception {
        mockMvc.perform(patch("/api/internal/vehicles/1/status")
                        .param("status", "RESERVED"))
                .andExpect(status().isBadRequest());

        verify(vehicleService, never()).updateStatus(anyLong(), anyString());
    }
}
