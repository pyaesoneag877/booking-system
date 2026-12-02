package com.example.bookingsystem.resource.dtos.pubicapi;

import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;

import java.time.Instant;

public record PublicBookingResponseDTO(
        String reference,
        BookingStatus status,
        String resourceName,
        Instant startTime,
        Instant endTime
) {
    public static PublicBookingResponseDTO from(Booking booking, String resourceName) {
        return new PublicBookingResponseDTO(
                booking.getPublicToken(),
                booking.getStatus(),
                resourceName,
                booking.getStartTime(),
                booking.getEndTime());
    }
}
