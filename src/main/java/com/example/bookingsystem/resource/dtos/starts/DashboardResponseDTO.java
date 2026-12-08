package com.example.bookingsystem.resource.dtos.starts;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DashboardResponseDTO(
        LocalDate from,
        LocalDate to,
        String timeZone,
        Summary summary,
        List<DailyCount> daily,
        Map<String, Long> byStatus,
        List<HourCount> byHour,
        List<ResourceCount> topResources
) {
    public record Summary(
            long total,
            long active,
            long cancelled,
            long completed,
            long noShow,
            Double noShowRatePercent,
            Double cancellationRatePercent
    ) {
    }

    public record DailyCount(LocalDate date, long active, long cancelled) {
    }

    public record HourCount(int hour, long bookings) {
    }

    public record ResourceCount(Long resourceId, String name, long bookings) {
    }
}
