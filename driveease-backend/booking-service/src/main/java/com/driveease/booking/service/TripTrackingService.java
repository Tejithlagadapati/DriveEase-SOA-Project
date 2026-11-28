package com.driveease.booking.service;

import com.driveease.booking.dto.TripTrackingRequest;
import com.driveease.booking.entity.TripTracking;

public interface TripTrackingService {

    TripTracking updateTripTracking(Long bookingId, TripTrackingRequest request);

    TripTracking getTripTracking(Long bookingId);
}
