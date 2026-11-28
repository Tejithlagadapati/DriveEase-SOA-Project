package com.driveease;

import com.driveease.vehicle.VehicleServiceApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Import;

@SpringBootConfiguration
@Import(VehicleServiceApplication.class)
public class TestVehicleConfiguration {
}
