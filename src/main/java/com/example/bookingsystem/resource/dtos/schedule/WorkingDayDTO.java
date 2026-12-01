package com.example.bookingsystem.resource.dtos.schedule;

import com.example.bookingsystem.resource.entities.schedule.WorkingHours;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

// used for both request and response
public record WorkingDayDTO(@NotNull(message = "dayOfWeek is required")
                            DayOfWeek dayOfWeek,

                            @NotNull(message = "openTime is required")
                            LocalTime openTime,

                            @NotNull(message = "closeTime is required")
                            LocalTime closeTime
) {
    public static WorkingDayDTO from(WorkingHours hours) {
        return new WorkingDayDTO(
                DayOfWeek.of(hours.getDayOfWeek()),
                hours.getOpenTime(),
                hours.getCloseTime());
    }
}
