package com.example.bookingsystem.resource.dtos.pubicapi;

import jakarta.validation.constraints.*;

import java.time.Instant;

public record PublicBookingRequestDTO(
        @NotNull(message = "resourceId is required")
        Long resourceId,

        @NotBlank(message = "customerName is required")
        @Size(max = 150, message = "customerName must be at most 150 characters")
        String customerName,

        @NotBlank(message = "customerEmail is required")
        @Email(message = "customerEmail must be a valid email address")
        @Size(max = 150, message = "customerEmail must be at most 150 characters")
        String customerEmail,

        @Size(max = 30, message = "customerPhone must be at most 30 characters")
        String customerPhone,

        @NotNull(message = "startTime is required")
        @Future(message = "startTime must be in the future")
        Instant startTime,

        @NotNull(message = "endTime is required")
        Instant endTime,

        @Size(max = 500, message = "notes must be at most 500 characters")
        String notes
) {
}
