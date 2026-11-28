package com.driveease.vehicle.service;

import com.driveease.vehicle.dto.VehicleRequest;
import com.driveease.vehicle.entity.Vehicle;

import java.util.List;

public interface VehicleService {

    Vehicle createVehicle(VehicleRequest request);

    List<Vehicle> getAllVehicles();

    Vehicle getVehicleById(Long id);

    Vehicle updateVehicle(Long id, VehicleRequest request);

    void deleteVehicle(Long id);

    List<Vehicle> getAvailableVehicles();

    List<Vehicle> getAvailableVehicles(Integer minPassengers);

    Vehicle updateStatus(Long id, String status);

    Vehicle assignDriverToVehicle(Long vehicleId, Long driverId);

    com.driveease.vehicle.entity.Driver getVehicleDriver(Long vehicleId);
}