package com.driveease.vehicle.service;

import com.driveease.vehicle.dto.VehicleRequest;
import com.driveease.vehicle.entity.Vehicle;
import com.driveease.vehicle.entity.VehicleStatus;
import com.driveease.vehicle.exception.VehicleNotFoundException;
import com.driveease.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceImplTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    private Vehicle sampleVehicle;
    private VehicleRequest sampleRequest;

    @BeforeEach
    void setUp() {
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

    // ==========================================
    // 1. Vehicle Creation
    // ==========================================

    @Test
    @DisplayName("Should successfully create vehicle when registration number is unique")
    void createVehicle_Success() {
        when(vehicleRepository.existsByRegistrationNumber("KA-01-AB-1234")).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle v = invocation.getArgument(0);
            v.setId(1L);
            return v;
        });

        Vehicle created = vehicleService.createVehicle(sampleRequest);

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getRegistrationNumber()).isEqualTo("KA-01-AB-1234");
        assertThat(created.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).existsByRegistrationNumber("KA-01-AB-1234");
        verify(vehicleRepository).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when registration number already exists")
    void createVehicle_DuplicateRegistrationNumber_ThrowsException() {
        when(vehicleRepository.existsByRegistrationNumber("KA-01-AB-1234")).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.createVehicle(sampleRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Vehicle with this registration number already exists");

        verify(vehicleRepository).existsByRegistrationNumber("KA-01-AB-1234");
        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    // ==========================================
    // 2. Vehicle Retrieval
    // ==========================================

    @Test
    @DisplayName("Should return vehicle when found by ID")
    void getVehicleById_Success() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        Vehicle result = vehicleService.getVehicleById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getRegistrationNumber()).isEqualTo("KA-01-AB-1234");
        verify(vehicleRepository).findById(1L);
    }

    @Test
    @DisplayName("Should throw VehicleNotFoundException when vehicle not found by ID")
    void getVehicleById_NotFound_ThrowsException() {
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.getVehicleById(99L))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessage("Vehicle not found with id: 99");

        verify(vehicleRepository).findById(99L);
    }

    @Test
    @DisplayName("Should return all vehicles")
    void getAllVehicles_Success() {
        when(vehicleRepository.findAll()).thenReturn(List.of(sampleVehicle));

        List<Vehicle> list = vehicleService.getAllVehicles();

        assertThat(list).hasSize(1);
        assertThat(list.get(0).getBrand()).isEqualTo("Toyota");
        verify(vehicleRepository).findAll();
    }

    // ==========================================
    // 3. Available Vehicle Listing
    // ==========================================

    @Test
    @DisplayName("Should return only available vehicles")
    void getAvailableVehicles_Success() {
        when(vehicleRepository.findByStatus(VehicleStatus.AVAILABLE)).thenReturn(List.of(sampleVehicle));

        List<Vehicle> available = vehicleService.getAvailableVehicles();

        assertThat(available).hasSize(1);
        assertThat(available.get(0).getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).findByStatus(VehicleStatus.AVAILABLE);
    }

    // ==========================================
    // 4. Vehicle Update
    // ==========================================

    @Test
    @DisplayName("Should update vehicle details successfully")
    void updateVehicle_Success() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VehicleRequest updateReq = new VehicleRequest();
        updateReq.setRegistrationNumber("KA-01-AB-9999");
        updateReq.setBrand("Honda");
        updateReq.setModel("Accord");
        updateReq.setVehicleType("Sedan");
        updateReq.setYear(2024);
        updateReq.setDailyRate(new BigDecimal("90.00"));

        Vehicle updated = vehicleService.updateVehicle(1L, updateReq);

        assertThat(updated.getRegistrationNumber()).isEqualTo("KA-01-AB-9999");
        assertThat(updated.getBrand()).isEqualTo("Honda");
        assertThat(updated.getModel()).isEqualTo("Accord");
        assertThat(updated.getYear()).isEqualTo(2024);
        assertThat(updated.getDailyRate()).isEqualByComparingTo("90.00");
        verify(vehicleRepository).findById(1L);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should throw VehicleNotFoundException when updating non-existent vehicle")
    void updateVehicle_NotFound_ThrowsException() {
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.updateVehicle(999L, sampleRequest))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessage("Vehicle not found with id: 999");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    // ==========================================
    // 5. Vehicle Deletion
    // ==========================================

    @Test
    @DisplayName("Should delete vehicle when found")
    void deleteVehicle_Success() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        doNothing().when(vehicleRepository).delete(sampleVehicle);

        vehicleService.deleteVehicle(1L);

        verify(vehicleRepository).findById(1L);
        verify(vehicleRepository).delete(sampleVehicle);
    }

    @Test
    @DisplayName("Should throw VehicleNotFoundException when deleting non-existent vehicle")
    void deleteVehicle_NotFound_ThrowsException() {
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.deleteVehicle(99L))
                .isInstanceOf(VehicleNotFoundException.class);

        verify(vehicleRepository, never()).delete(any(Vehicle.class));
    }

    // ==========================================
    // 6. Valid Vehicle Status Transitions
    // ==========================================

    @Test
    @DisplayName("Should return same vehicle when target status equals current status")
    void updateStatus_SameStatus_NoOp() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        Vehicle result = vehicleService.updateStatus(1L, "AVAILABLE");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should transition status from AVAILABLE to RESERVED")
    void updateStatus_AvailableToReserved_Success() {
        sampleVehicle.setStatus(VehicleStatus.AVAILABLE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "RESERVED");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should transition status from RESERVED to RENTED")
    void updateStatus_ReservedToRented_Success() {
        sampleVehicle.setStatus(VehicleStatus.RESERVED);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "RENTED");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.RENTED);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should transition status from RESERVED to AVAILABLE (cancelled reservation)")
    void updateStatus_ReservedToAvailable_Success() {
        sampleVehicle.setStatus(VehicleStatus.RESERVED);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "AVAILABLE");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should transition status from RENTED to AVAILABLE (vehicle returned)")
    void updateStatus_RentedToAvailable_Success() {
        sampleVehicle.setStatus(VehicleStatus.RENTED);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "AVAILABLE");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should transition status from AVAILABLE to MAINTENANCE")
    void updateStatus_AvailableToMaintenance_Success() {
        sampleVehicle.setStatus(VehicleStatus.AVAILABLE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "MAINTENANCE");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should transition status from MAINTENANCE to AVAILABLE")
    void updateStatus_MaintenanceToAvailable_Success() {
        sampleVehicle.setStatus(VehicleStatus.MAINTENANCE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "AVAILABLE");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).save(sampleVehicle);
    }

    @Test
    @DisplayName("Should handle case-insensitive status string")
    void updateStatus_CaseInsensitive_Success() {
        sampleVehicle.setStatus(VehicleStatus.AVAILABLE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(i -> i.getArgument(0));

        Vehicle result = vehicleService.updateStatus(1L, "reserved");

        assertThat(result.getStatus()).isEqualTo(VehicleStatus.RESERVED);
    }

    // ==========================================
    // 7. Invalid Vehicle Status Transitions
    // ==========================================

    @Test
    @DisplayName("Should throw IllegalArgumentException for unknown vehicle status name")
    void updateStatus_UnknownStatus_ThrowsIllegalArgumentException() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        assertThatThrownBy(() -> vehicleService.updateStatus(1L, "FLYING"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid vehicle status: FLYING");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should throw IllegalStateException on invalid transition: AVAILABLE -> RENTED")
    void updateStatus_AvailableToRented_ThrowsIllegalStateException() {
        sampleVehicle.setStatus(VehicleStatus.AVAILABLE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        assertThatThrownBy(() -> vehicleService.updateStatus(1L, "RENTED"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid vehicle status transition: AVAILABLE → RENTED");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should throw IllegalStateException on invalid transition: RENTED -> RESERVED")
    void updateStatus_RentedToReserved_ThrowsIllegalStateException() {
        sampleVehicle.setStatus(VehicleStatus.RENTED);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        assertThatThrownBy(() -> vehicleService.updateStatus(1L, "RESERVED"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid vehicle status transition: RENTED → RESERVED");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should throw IllegalStateException on invalid transition: MAINTENANCE -> RESERVED")
    void updateStatus_MaintenanceToReserved_ThrowsIllegalStateException() {
        sampleVehicle.setStatus(VehicleStatus.MAINTENANCE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        assertThatThrownBy(() -> vehicleService.updateStatus(1L, "RESERVED"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid vehicle status transition: MAINTENANCE → RESERVED");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should throw IllegalStateException on invalid transition: INACTIVE -> AVAILABLE")
    void updateStatus_InactiveToAvailable_ThrowsIllegalStateException() {
        sampleVehicle.setStatus(VehicleStatus.INACTIVE);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(sampleVehicle));

        assertThatThrownBy(() -> vehicleService.updateStatus(1L, "AVAILABLE"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid vehicle status transition: INACTIVE → AVAILABLE");

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }
}
