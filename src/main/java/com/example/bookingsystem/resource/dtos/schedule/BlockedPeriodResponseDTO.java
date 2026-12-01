package com.example.bookingsystem.resource.dtos.schedule;

import com.example.bookingsystem.resource.entities.schedule.BlockedPeriod;

import java.time.LocalDate;

public record BlockedPeriodResponseDTO(
        Long id,
        LocalDate startDate,
        LocalDate endDate,
        String reason
) {
    public static BlockedPeriodResponseDTO from(BlockedPeriod period) {
        return new BlockedPeriodResponseDTO(
                period.getId(),
                period.getStartDate(),
                period.getEndDate(),
                period.getReason());
    }
}
