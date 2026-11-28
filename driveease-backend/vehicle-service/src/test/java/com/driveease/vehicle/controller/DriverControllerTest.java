package com.driveease.vehicle.controller;

import com.driveease.vehicle.dto.DriverRequest;
import com.driveease.vehicle.entity.Driver;
import com.driveease.vehicle.exception.DriverNotFoundException;
import com.driveease.vehicle.exception.GlobalExceptionHandler;
import com.driveease.vehicle.service.DriverService;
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
class DriverControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DriverService driverService;

    @InjectMocks
    private DriverController driverController;

    private ObjectMapper objectMapper;
    private Driver sampleDriver;
    private DriverRequest sampleRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        mockMvc = MockMvcBuilders
                .standaloneSetup(driverController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleDriver = new Driver(1L, "Ramesh Kumar", "9876543210", "DL-IND-001");
        sampleRequest = new DriverRequest("Ramesh Kumar", "9876543210", "DL-IND-001");
    }

    @Test
    @DisplayName("POST /api/drivers - Success returns 201")
    void createDriver_Success() throws Exception {
        when(driverService.createDriver(any(DriverRequest.class))).thenReturn(sampleDriver);

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("Ramesh Kumar")))
                .andExpect(jsonPath("$.phone", is("9876543210")));
    }

    @Test
    @DisplayName("GET /api/drivers - Returns 200 list")
    void getAllDrivers_Success() throws Exception {
        when(driverService.getAllDrivers()).thenReturn(List.of(sampleDriver));

        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Ramesh Kumar")));
    }

    @Test
    @DisplayName("GET /api/drivers/{id} - Success returns 200")
    void getDriverById_Success() throws Exception {
        when(driverService.getDriverById(1L)).thenReturn(sampleDriver);

        mockMvc.perform(get("/api/drivers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("Ramesh Kumar")));
    }

    @Test
    @DisplayName("GET /api/drivers/{id} - Not found returns 404")
    void getDriverById_NotFound() throws Exception {
        when(driverService.getDriverById(99L)).thenThrow(new DriverNotFoundException("Driver not found with id: 99"));

        mockMvc.perform(get("/api/drivers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Driver not found with id: 99")));
    }

    @Test
    @DisplayName("PUT /api/drivers/{id} - Success returns 200")
    void updateDriver_Success() throws Exception {
        Driver updated = new Driver(1L, "Ramesh Updated", "9876543210", "DL-IND-001");
        when(driverService.updateDriver(eq(1L), any(DriverRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/drivers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Ramesh Updated")));
    }

    @Test
    @DisplayName("DELETE /api/drivers/{id} - Success returns 204")
    void deleteDriver_Success() throws Exception {
        doNothing().when(driverService).deleteDriver(1L);

        mockMvc.perform(delete("/api/drivers/1"))
                .andExpect(status().isNoContent());

        verify(driverService).deleteDriver(1L);
    }
}
