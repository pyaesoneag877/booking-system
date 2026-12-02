package com.example.bookingsystem.resource.services.schedule;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.schedule.AvailabilityResponseDTO;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.entities.schedule.WorkingHours;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.repositories.schedule.BlockedPeriodRepository;
import com.example.bookingsystem.resource.repositories.schedule.WorkingHoursRepository;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    // Same statuses that the database constraint treats as occupying the time
    private static final List<BookingStatus> BLOCKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED);

    private final ResourceRepository resourceRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final BlockedPeriodRepository blockedPeriodRepository;
    private final BookingRepository bookingRepository;
    private final ScheduleService scheduleService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public AvailabilityResponseDTO availability(Long resourceId, LocalDate date,
                                             int durationMinutes, int stepMinutes) {
        return availability(currentUser.organizationId(), resourceId, date, durationMinutes, stepMinutes);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponseDTO availability(Long organizationId, Long resourceId, LocalDate date,
                                             int durationMinutes, int stepMinutes) {
        if (durationMinutes < 5 || durationMinutes > 480) {
            throw new BadRequestException("durationMinutes must be between 5 and 480");
        }
        if (stepMinutes < 5 || stepMinutes > 240) {
            throw new BadRequestException("stepMinutes must be between 5 and 240");
        }

        Resource resource = resourceRepository
                .findByIdAndOrganizationId(resourceId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource " + resourceId + " not found"));

        ZoneId zone = scheduleService.organizationZone(organizationId);
        List<AvailabilityResponseDTO.Slot> slots = resource.isActive()
                ? computeSlots(resourceId, date, zone, durationMinutes, stepMinutes)
                : List.of();

        return new AvailabilityResponseDTO(date, zone.getId(), durationMinutes, slots);
    }

    private List<AvailabilityResponseDTO.Slot> computeSlots(Long resourceId, LocalDate date, ZoneId zone,
                                                            int durationMinutes, int stepMinutes) {
        Optional<WorkingHours> hours = workingHoursRepository
                .findByResourceIdAndDayOfWeek(resourceId, date.getDayOfWeek().getValue());
        if (hours.isEmpty() || blockedPeriodRepository
                .existsByResourceIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(resourceId, date, date)) {
            return List.of();
        }

        ZonedDateTime open = date.atTime(hours.get().getOpenTime()).atZone(zone);
        ZonedDateTime close = date.atTime(hours.get().getCloseTime()).atZone(zone);
        List<Booking> booked = bookingRepository.findBlocking(
                resourceId, BLOCKING_STATUSES, open.toInstant(), close.toInstant());
        Instant now = Instant.now();

        List<AvailabilityResponseDTO.Slot> slots = new ArrayList<>();
        for (ZonedDateTime start = open;
             !start.plusMinutes(durationMinutes).isAfter(close);
             start = start.plusMinutes(stepMinutes)) {
            ZonedDateTime end = start.plusMinutes(durationMinutes);
            Instant slotStart = start.toInstant();
            Instant slotEnd = end.toInstant();

            boolean free = slotStart.isAfter(now) && booked.stream()
                    .noneMatch(b -> b.getStartTime().isBefore(slotEnd) && b.getEndTime().isAfter(slotStart));
            if (free) {
                slots.add(new AvailabilityResponseDTO.Slot(slotStart, slotEnd, start.toLocalTime(), end.toLocalTime()));
            }
        }
        return slots;
    }
}
