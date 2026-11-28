package com.driveease.vehicle.service;

import com.driveease.vehicle.entity.Driver;
import com.driveease.vehicle.entity.Vehicle;
import com.driveease.vehicle.entity.VehicleStatus;
import com.driveease.vehicle.exception.DriverNotFoundException;
import com.driveease.vehicle.exception.VehicleNotFoundException;
import com.driveease.vehicle.repository.DriverRepository;
import com.driveease.vehicle.repository.VehicleRepository;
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
class VehicleDriverAssignmentTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private DriverRepository driverRepository;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    private Vehicle vehicle1;
    private Vehicle vehicle2;
    private Driver driver1;
    private Driver driver2;

    @BeforeEach
    void setUp() {
        driver1 = new Driver(10L, "Driver Ramesh", "9876543210", "DL-IND-010");
        driver2 = new Driver(20L, "Driver Suresh", "9876543222", "DL-IND-020");

        vehicle1 = new Vehicle();
        vehicle1.setId(1L);
        vehicle1.setRegistrationNumber("KA-01-AA-1111");
        vehicle1.setBrand("Toyota");
        vehicle1.setModel("Innova");
        vehicle1.setVehicleType("SUV");
        vehicle1.setYear(2024);
        vehicle1.setDailyRate(new BigDecimal("2500.00"));
        vehicle1.setRatePerKm(new BigDecimal("15.00"));
        vehicle1.setStatus(VehicleStatus.AVAILABLE);

        vehicle2 = new Vehicle();
        vehicle2.setId(2L);
        vehicle2.setRegistrationNumber("AP-02-BB-2222");
        vehicle2.setBrand("Hyundai");
        vehicle2.setModel("Creta");
        vehicle2.setVehicleType("SUV");
        vehicle2.setYear(2025);
        vehicle2.setDailyRate(new BigDecimal("2000.00"));
        vehicle2.setRatePerKm(new BigDecimal("18.00"));
        vehicle2.setStatus(VehicleStatus.AVAILABLE);
    }

    @Test
    @DisplayName("assignDriverToVehicle - Assign driver to vehicle successfully")
    void assignDriver_Success() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(driverRepository.findById(10L)).thenReturn(Optional.of(driver1));
        when(vehicleRepository.findByDriverId(10L)).thenReturn(Optional.empty());
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        Vehicle assigned = vehicleService.assignDriverToVehicle(1L, 10L);

        assertThat(assigned.getDriver()).isNotNull();
        assertThat(assigned.getDriver().getId()).isEqualTo(10L);
        assertThat(assigned.getDriver().getName()).isEqualTo("Driver Ramesh");
        verify(vehicleRepository).save(vehicle1);
    }

    @Test
    @DisplayName("assignDriverToVehicle - Safely releases driver from previous vehicle on reassignment")
    void assignDriver_Reassignment_SafelyReleasesOldVehicle() {
        // Driver 10 is currently assigned to Vehicle 2
        vehicle2.setDriver(driver1);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(driverRepository.findById(10L)).thenReturn(Optional.of(driver1));
        when(vehicleRepository.findByDriverId(10L)).thenReturn(Optional.of(vehicle2));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        // Now assign Driver 10 to Vehicle 1
        Vehicle assigned = vehicleService.assignDriverToVehicle(1L, 10L);

        // Vehicle 2 must have driver released (null)
        assertThat(vehicle2.getDriver()).isNull();
        verify(vehicleRepository).save(vehicle2);

        // Vehicle 1 must have Driver 10
        assertThat(assigned.getDriver()).isEqualTo(driver1);
        verify(vehicleRepository).save(vehicle1);
    }

    @Test
    @DisplayName("assignDriverToVehicle - Nonexistent Vehicle throws VehicleNotFoundException")
    void assignDriver_NonexistentVehicle_ThrowsException() {
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.assignDriverToVehicle(99L, 10L))
                .isInstanceOf(VehicleNotFoundException.class);
    }

    @Test
    @DisplayName("assignDriverToVehicle - Nonexistent Driver throws DriverNotFoundException")
    void assignDriver_NonexistentDriver_ThrowsException() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(driverRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.assignDriverToVehicle(1L, 99L))
                .isInstanceOf(DriverNotFoundException.class);
    }

    @Test
    @DisplayName("getVehicleDriver - Success")
    void getVehicleDriver_Success() {
        vehicle1.setDriver(driver1);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));

        Driver driver = vehicleService.getVehicleDriver(1L);

        assertThat(driver).isNotNull();
        assertThat(driver.getName()).isEqualTo("Driver Ramesh");
    }

    @Test
    @DisplayName("getVehicleDriver - When vehicle has no driver throws DriverNotFoundException")
    void getVehicleDriver_NoDriver_ThrowsException() {
        vehicle1.setDriver(null);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));

        assertThatThrownBy(() -> vehicleService.getVehicleDriver(1L))
                .isInstanceOf(DriverNotFoundException.class)
                .hasMessageContaining("No driver assigned");
    }
}
