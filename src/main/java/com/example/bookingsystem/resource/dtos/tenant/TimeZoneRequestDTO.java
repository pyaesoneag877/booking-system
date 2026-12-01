package com.example.bookingsystem.resource.dtos.tenant;

import jakarta.validation.constraints.NotBlank;

public record TimeZoneRequestDTO(
        @NotBlank(message = "timeZone is required")
        String timeZone
) {
}
