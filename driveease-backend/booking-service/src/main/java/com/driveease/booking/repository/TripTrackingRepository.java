package com.driveease.booking.repository;

import com.driveease.booking.entity.TripTracking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TripTrackingRepository extends JpaRepository<TripTracking, Long> {

    Optional<TripTracking> findByBookingId(Long bookingId);
}
