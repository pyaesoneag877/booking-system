package com.example.bookingsystem.resource.dtos.schedule;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BlockedPeriodRequestDTO(
        @NotNull(message = "startDate is required")
        LocalDate startDate,

        @NotNull(message = "endDate is required")
        LocalDate endDate,

        @Size(max = 200, message = "reason must be at most 200 characters")
        String reason
) {
}
