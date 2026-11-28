package com.driveease.gateway;

import com.driveease.booking.BookingServiceApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Import;

@SpringBootConfiguration
@Import(BookingServiceApplication.class)
public class TestBookingConfiguration {
}
