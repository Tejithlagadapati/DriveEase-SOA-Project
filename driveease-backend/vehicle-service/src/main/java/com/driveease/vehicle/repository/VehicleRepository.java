package com.driveease.vehicle.repository;

import com.driveease.vehicle.entity.Vehicle;
import com.driveease.vehicle.entity.VehicleStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository
        extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByRegistrationNumber(
            String registrationNumber);

    List<Vehicle> findByStatus(
            VehicleStatus status);

    List<Vehicle> findByStatusAndMaxCapacityGreaterThanEqual(
            VehicleStatus status,
            Integer minCapacity);

    boolean existsByRegistrationNumber(
            String registrationNumber);

    Optional<Vehicle> findByDriverId(
            Long driverId);

    boolean existsByDriverId(
            Long driverId);
}