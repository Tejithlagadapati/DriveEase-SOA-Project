package com.driveease.booking.service.distance;

import java.math.BigDecimal;

public interface DistanceCalculationService {

    /**
     * Calculates the actual road distance in kilometres between source and destination places.
     *
     * @param sourcePlace      the origin place or coordinates
     * @param destinationPlace the destination place or coordinates
     * @return the road distance in kilometres with appropriate decimal scale
     * @throws IllegalArgumentException if source or destination is invalid, blank, or identical
     * @throws DistanceCalculationException if the routing provider fails, times out, or is unavailable
     */
    BigDecimal calculateDistance(String sourcePlace, String destinationPlace);
}
