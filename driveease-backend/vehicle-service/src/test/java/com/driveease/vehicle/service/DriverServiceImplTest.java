package com.driveease.vehicle.service;

import com.driveease.vehicle.dto.DriverRequest;
import com.driveease.vehicle.entity.Driver;
import com.driveease.vehicle.exception.DriverNotFoundException;
import com.driveease.vehicle.repository.DriverRepository;
import com.driveease.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverServiceImplTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private DriverServiceImpl driverService;

    private Driver sampleDriver;
    private DriverRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleDriver = new Driver(1L, "Rajesh Kumar", "9876543210", "DL-IND-001");
        sampleRequest = new DriverRequest("Rajesh Kumar", "9876543210", "DL-IND-001");
    }

    @Test
    @DisplayName("createDriver - Success")
    void createDriver_Success() {
        when(driverRepository.existsByPhone(sampleRequest.getPhone())).thenReturn(false);
        when(driverRepository.existsByLicenseNumber(sampleRequest.getLicenseNumber())).thenReturn(false);
        when(driverRepository.save(any(Driver.class))).thenReturn(sampleDriver);

        Driver created = driverService.createDriver(sampleRequest);

        assertThat(created).isNotNull();
        assertThat(created.getName()).isEqualTo("Rajesh Kumar");
        assertThat(created.getPhone()).isEqualTo("9876543210");
        assertThat(created.getLicenseNumber()).isEqualTo("DL-IND-001");
        verify(driverRepository).save(any(Driver.class));
    }

    @Test
    @DisplayName("createDriver - Duplicate Phone throws IllegalArgumentException")
    void createDriver_DuplicatePhone_ThrowsException() {
        when(driverRepository.existsByPhone(sampleRequest.getPhone())).thenReturn(true);

        assertThatThrownBy(() -> driverService.createDriver(sampleRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");

        verify(driverRepository, never()).save(any());
    }

    @Test
    @DisplayName("createDriver - Duplicate License throws IllegalArgumentException")
    void createDriver_DuplicateLicense_ThrowsException() {
        when(driverRepository.existsByPhone(sampleRequest.getPhone())).thenReturn(false);
        when(driverRepository.existsByLicenseNumber(sampleRequest.getLicenseNumber())).thenReturn(true);

        assertThatThrownBy(() -> driverService.createDriver(sampleRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");

        verify(driverRepository, never()).save(any());
    }

    @Test
    @DisplayName("getAllDrivers - Returns list")
    void getAllDrivers_ReturnsList() {
        when(driverRepository.findAll()).thenReturn(List.of(sampleDriver));

        List<Driver> drivers = driverService.getAllDrivers();

        assertThat(drivers).hasSize(1);
        assertThat(drivers.get(0).getName()).isEqualTo("Rajesh Kumar");
    }

    @Test
    @DisplayName("getDriverById - Success")
    void getDriverById_Success() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));

        Driver driver = driverService.getDriverById(1L);

        assertThat(driver.getId()).isEqualTo(1L);
        assertThat(driver.getName()).isEqualTo("Rajesh Kumar");
    }

    @Test
    @DisplayName("getDriverById - Not Found throws DriverNotFoundException")
    void getDriverById_NotFound_ThrowsException() {
        when(driverRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> driverService.getDriverById(99L))
                .isInstanceOf(DriverNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("updateDriver - Success")
    void updateDriver_Success() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));
        when(driverRepository.findByPhone("9999999999")).thenReturn(Optional.empty());
        when(driverRepository.findByLicenseNumber("DL-NEW-002")).thenReturn(Optional.empty());
        when(driverRepository.save(any(Driver.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DriverRequest updateReq = new DriverRequest("Rajesh Updated", "9999999999", "DL-NEW-002");
        Driver updated = driverService.updateDriver(1L, updateReq);

        assertThat(updated.getName()).isEqualTo("Rajesh Updated");
        assertThat(updated.getPhone()).isEqualTo("9999999999");
        assertThat(updated.getLicenseNumber()).isEqualTo("DL-NEW-002");
    }

    @Test
    @DisplayName("deleteDriver - Success when unassigned")
    void deleteDriver_Unassigned_Success() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));
        when(vehicleRepository.existsByDriverId(1L)).thenReturn(false);

        driverService.deleteDriver(1L);

        verify(driverRepository).delete(sampleDriver);
    }

    @Test
    @DisplayName("deleteDriver - Fails with IllegalStateException when assigned to a vehicle")
    void deleteDriver_Assigned_ThrowsException() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(sampleDriver));
        when(vehicleRepository.existsByDriverId(1L)).thenReturn(true);

        assertThatThrownBy(() -> driverService.deleteDriver(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("assigned to a vehicle");

        verify(driverRepository, never()).delete(any());
    }
}
