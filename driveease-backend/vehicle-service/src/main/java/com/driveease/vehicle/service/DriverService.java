package com.driveease.vehicle.service;

import com.driveease.vehicle.dto.DriverRequest;
import com.driveease.vehicle.entity.Driver;

import java.util.List;

public interface DriverService {

    Driver createDriver(DriverRequest request);

    List<Driver> getAllDrivers();

    Driver getDriverById(Long id);

    Driver updateDriver(Long id, DriverRequest request);

    void deleteDriver(Long id);
}
