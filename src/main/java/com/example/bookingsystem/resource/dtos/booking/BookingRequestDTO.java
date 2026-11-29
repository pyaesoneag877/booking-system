package com.example.bookingsystem.resource.dtos.booking;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record BookingRequestDTO(
        @NotNull(message = "resourceId is required")
        Long resourceId,

        @NotNull(message = "customerId is required")
        Long customerId,

        @NotNull(message = "startTime is required")
        @Future(message = "startTime must be in the future")
        Instant startTime,

        @NotNull(message = "endTime is required")
        Instant endTime,

        @Size(max = 500, message = "notes must be at most 500 characters")
        String notes
) {
}
