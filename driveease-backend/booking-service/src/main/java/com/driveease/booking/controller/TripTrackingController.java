package com.driveease.booking.controller;

import com.driveease.booking.dto.TripTrackingRequest;
import com.driveease.booking.entity.TripTracking;
import com.driveease.booking.service.TripTrackingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes trip tracking endpoints under the bookings resource.
 */
@RestController
@RequestMapping("/api/bookings")
public class TripTrackingController {

    private final TripTrackingService tripTrackingService;

    public TripTrackingController(TripTrackingService tripTrackingService) {
        this.tripTrackingService = tripTrackingService;
    }

    @PatchMapping("/{id}/tracking")
    public TripTracking updateTripTracking(
            @PathVariable Long id,
            @Valid @RequestBody TripTrackingRequest request) {
        return tripTrackingService.updateTripTracking(id, request);
    }

    @GetMapping("/{id}/tracking")
    public TripTracking getTripTracking(@PathVariable Long id) {
        return tripTrackingService.getTripTracking(id);
    }
}
