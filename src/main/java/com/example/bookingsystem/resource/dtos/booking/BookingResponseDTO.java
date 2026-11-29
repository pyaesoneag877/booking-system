package com.example.bookingsystem.resource.dtos.booking;

import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;

import java.time.Instant;

public record BookingResponseDTO(
    Long id,
    Long resourceId,
    Long customerId,
    Instant startTime,
    Instant endTime,
    BookingStatus status,
    String notes,
    Instant createdAt
) {
    public static BookingResponseDTO from(Booking booking) {
        return new BookingResponseDTO(
                booking.getId(),
                booking.getResourceId(),
                booking.getCustomerId(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getStatus(),
                booking.getNotes(),
                booking.getCreatedAt());
    }
}
