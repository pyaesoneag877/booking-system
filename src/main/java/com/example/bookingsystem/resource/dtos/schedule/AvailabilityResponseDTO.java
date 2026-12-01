package com.example.bookingsystem.resource.dtos.schedule;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AvailabilityResponseDTO(
        LocalDate date,
        String timeZone,
        int durationMinutes,
        List<Slot> slots
) {
    public record Slot(
            Instant startTime,
            Instant endTime,
            LocalTime localStartTime,
            LocalTime localEndTime
    ) {
    }
}
