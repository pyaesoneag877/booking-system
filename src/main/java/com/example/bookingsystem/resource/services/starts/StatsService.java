package com.example.bookingsystem.resource.services.starts;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.resource.dtos.starts.DashboardResponseDTO;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import com.example.bookingsystem.resource.services.schedule.ScheduleService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int MAX_DAYS = 366;

    private static final String STATUS_SQL = """
            select status, count(*)
            from booking
            where organization_id = ? and start_time >= ? and start_time < ?
            group by status
            """;

    private static final String DAILY_SQL = """
            select (b.start_time at time zone cast(? as text))::date as day,
                   count(*) filter (where b.status <> 'CANCELLED') as active,
                   count(*) filter (where b.status = 'CANCELLED') as cancelled
            from booking b
            where b.organization_id = ? and b.start_time >= ? and b.start_time < ?
            group by 1
            order by 1
            """;

    private static final String HOUR_SQL = """
            select cast(extract(hour from (b.start_time at time zone cast(? as text))) as int) as hour,
                   count(*)
            from booking b
            where b.organization_id = ? and b.start_time >= ? and b.start_time < ?
              and b.status <> 'CANCELLED'
            group by 1
            order by 1
            """;

    private static final String RESOURCE_SQL = """
            select r.id, r.name, count(*) as bookings
            from booking b
            join resource r on r.id = b.resource_id
            where b.organization_id = ? and b.start_time >= ? and b.start_time < ?
              and b.status <> 'CANCELLED'
            group by r.id, r.name
            order by bookings desc, r.name
            limit 10
            """;

    private final JdbcTemplate jdbc;
    private final ScheduleService scheduleService;
    private final CurrentUser currentUser;

    private record StatusCount(String status, long count) {
    }

    @Transactional(readOnly = true)
    public DashboardResponseDTO dashboard(LocalDate from, LocalDate to) {
        ZoneId zone = scheduleService.organizationZone();
        LocalDate toDate = (to != null) ? to : LocalDate.now(zone);
        LocalDate fromDate = (from != null) ? from : toDate.minusDays(29);
        if (toDate.isBefore(fromDate)) {
            throw new BadRequestException("'to' must be on or after 'from'");
        }
        if (ChronoUnit.DAYS.between(fromDate, toDate) >= MAX_DAYS) {
            throw new BadRequestException("The date range can be at most " + MAX_DAYS + " days");
        }

        Long organizationId = currentUser.organizationId();
        String zoneId = zone.getId();
        OffsetDateTime start = fromDate.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime end = toDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime();

        // bookings per status (every status is listed, even with zero)
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        jdbc.query(STATUS_SQL, (rs, i) -> new StatusCount(rs.getString(1), rs.getLong(2)),
                        organizationId, start, end)
                .forEach(row -> byStatus.put(row.status(), row.count()));

        // bookings per day (days without bookings are filled with zero)
        Map<LocalDate, DashboardResponseDTO.DailyCount> foundDays = jdbc.query(DAILY_SQL,
                        (rs, i) -> new DashboardResponseDTO.DailyCount(rs.getObject(1, LocalDate.class), rs.getLong(2), rs.getLong(3)),
                        zoneId, organizationId, start, end)
                .stream()
                .collect(Collectors.toMap(DashboardResponseDTO.DailyCount::date, Function.identity()));
        List<DashboardResponseDTO.DailyCount> daily = fromDate.datesUntil(toDate.plusDays(1))
                .map(day -> foundDays.getOrDefault(day, new DashboardResponseDTO.DailyCount(day, 0, 0)))
                .toList();

        // bookings per hour of the day, in the business time zone
        Map<Integer, Long> foundHours = new HashMap<>();
        jdbc.query(HOUR_SQL, (rs, i) -> new DashboardResponseDTO.HourCount(rs.getInt(1), rs.getLong(2)),
                        zoneId, organizationId, start, end)
                .forEach(row -> foundHours.put(row.hour(), row.bookings()));
        List<DashboardResponseDTO.HourCount> byHour = IntStream.range(0, 24)
                .mapToObj(hour -> new DashboardResponseDTO.HourCount(hour, foundHours.getOrDefault(hour, 0L)))
                .toList();

        List<DashboardResponseDTO.ResourceCount> topResources = jdbc.query(RESOURCE_SQL,
                (rs, i) -> new DashboardResponseDTO.ResourceCount(rs.getLong(1), rs.getString(2), rs.getLong(3)),
                organizationId, start, end);

        return new DashboardResponseDTO(fromDate, toDate, zoneId, summary(byStatus),
                daily, byStatus, byHour, topResources);
    }

    private DashboardResponseDTO.Summary summary(Map<String, Long> byStatus) {
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long cancelled = byStatus.get(BookingStatus.CANCELLED.name());
        long completed = byStatus.get(BookingStatus.COMPLETED.name());
        long noShow = byStatus.get(BookingStatus.NO_SHOW.name());

        Double noShowRate = (completed + noShow) > 0 ? round(noShow * 100.0 / (completed + noShow)) : null;
        Double cancellationRate = total > 0 ? round(cancelled * 100.0 / total) : null;
        return new DashboardResponseDTO.Summary(total, total - cancelled, cancelled, completed, noShow, noShowRate, cancellationRate);
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}