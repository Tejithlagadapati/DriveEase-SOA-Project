package com.driveease.vehicle.service;

import com.driveease.vehicle.dto.DriverRequest;
import com.driveease.vehicle.entity.Driver;
import com.driveease.vehicle.exception.DriverNotFoundException;
import com.driveease.vehicle.repository.DriverRepository;
import com.driveease.vehicle.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DriverServiceImpl implements DriverService {

    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;

    public DriverServiceImpl(DriverRepository driverRepository, VehicleRepository vehicleRepository) {
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Override
    @Transactional
    public Driver createDriver(DriverRequest request) {
        if (driverRepository.existsByPhone(request.getPhone())) {
            throw new IllegalArgumentException("Driver with phone number " + request.getPhone() + " already exists");
        }
        if (driverRepository.existsByLicenseNumber(request.getLicenseNumber())) {
            throw new IllegalArgumentException("Driver with license number " + request.getLicenseNumber() + " already exists");
        }

        Driver driver = new Driver();
        driver.setName(request.getName());
        driver.setPhone(request.getPhone());
        driver.setLicenseNumber(request.getLicenseNumber());

        return driverRepository.save(driver);
    }

    @Override
    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    @Override
    public Driver getDriverById(Long id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> new DriverNotFoundException("Driver not found with id: " + id));
    }

    @Override
    @Transactional
    public Driver updateDriver(Long id, DriverRequest request) {
        Driver driver = getDriverById(id);

        driverRepository.findByPhone(request.getPhone()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Driver with phone number " + request.getPhone() + " already exists");
            }
        });

        driverRepository.findByLicenseNumber(request.getLicenseNumber()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Driver with license number " + request.getLicenseNumber() + " already exists");
            }
        });

        driver.setName(request.getName());
        driver.setPhone(request.getPhone());
        driver.setLicenseNumber(request.getLicenseNumber());

        return driverRepository.save(driver);
    }

    @Override
    @Transactional
    public void deleteDriver(Long id) {
        Driver driver = getDriverById(id);

        if (vehicleRepository.existsByDriverId(id)) {
            throw new IllegalStateException("Cannot delete driver who is currently assigned to a vehicle");
        }

        driverRepository.delete(driver);
    }
}
