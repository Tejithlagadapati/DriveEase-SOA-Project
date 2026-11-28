package com.driveease.booking.service;

import com.driveease.booking.dto.TripTrackingRequest;
import com.driveease.booking.entity.Booking;
import com.driveease.booking.entity.BookingStatus;
import com.driveease.booking.entity.TripTracking;
import com.driveease.booking.repository.TripTrackingRepository;
import org.springframework.stereotype.Service;

/**
 * Manages live trip tracking updates and retrieval for bookings.
 */
@Service
public class TripTrackingServiceImpl implements TripTrackingService {

    private final TripTrackingRepository tripTrackingRepository;
    private final BookingService bookingService;

    public TripTrackingServiceImpl(
            TripTrackingRepository tripTrackingRepository,
            BookingService bookingService) {
        this.tripTrackingRepository = tripTrackingRepository;
        this.bookingService = bookingService;
    }

    @Override
    public TripTracking updateTripTracking(Long bookingId, TripTrackingRequest request) {
        Booking booking = bookingService.getBookingById(bookingId);

        if (booking.getStatus() != BookingStatus.CONFIRMED
                && booking.getStatus() != BookingStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Trip tracking can only be updated for CONFIRMED or ACTIVE bookings"
            );
        }

        TripTracking tracking = tripTrackingRepository.findByBookingId(bookingId)
                .orElseGet(() -> {
                    TripTracking created = new TripTracking();
                    created.setBookingId(bookingId);
                    return created;
                });

        tracking.setTripStage(request.getTripStage());
        tracking.setLatitude(request.getLatitude());
        tracking.setLongitude(request.getLongitude());
        tracking.setCurrentLocation(request.getCurrentLocation());
        tracking.setNotes(request.getNotes());

        return tripTrackingRepository.save(tracking);
    }

    @Override
    public TripTracking getTripTracking(Long bookingId) {
        // Reuses bookingService ownership and existence checks
        bookingService.getBookingById(bookingId);

        return tripTrackingRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalStateException(
                        "Trip tracking is not available yet for booking: " + bookingId
                ));
    }
}
