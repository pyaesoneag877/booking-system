package com.example.bookingsystem.resource.dtos.schedule;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WorkingHoursRequestDTO(
        @NotNull(message = "days is required")
        @Size(max = 7, message = "days can have at most 7 entries")
        @Valid
        List<WorkingDayDTO> days
) {
}
