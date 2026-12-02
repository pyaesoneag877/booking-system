package com.example.bookingsystem.resource.services.schedule;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.schedule.BlockedPeriodRequestDTO;
import com.example.bookingsystem.resource.dtos.schedule.BlockedPeriodResponseDTO;
import com.example.bookingsystem.resource.dtos.schedule.WorkingDayDTO;
import com.example.bookingsystem.resource.dtos.schedule.WorkingHoursRequestDTO;
import com.example.bookingsystem.resource.entities.schedule.BlockedPeriod;
import com.example.bookingsystem.resource.entities.schedule.WorkingHours;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.repositories.schedule.BlockedPeriodRepository;
import com.example.bookingsystem.resource.repositories.schedule.WorkingHoursRepository;
import com.example.bookingsystem.resource.repositories.tenant.OrganizationRepository;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ResourceRepository resourceRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final BlockedPeriodRepository blockedPeriodRepository;
    private final OrganizationRepository organizationRepository;
    private final CurrentUser currentUser;

    // ---------- working hours ----------

    @Transactional(readOnly = true)
    public List<WorkingDayDTO> getWorkingHours(Long resourceId) {
        requireResource(resourceId);
        return workingHoursRepository.findByResourceIdOrderByDayOfWeekAsc(resourceId)
                .stream().map(WorkingDayDTO::from).toList();
    }

    @Transactional
    public List<WorkingDayDTO> replaceWorkingHours(Long resourceId, WorkingHoursRequestDTO request) {
        requireResource(resourceId);

        Set<DayOfWeek> seen = EnumSet.noneOf(DayOfWeek.class);
        for (WorkingDayDTO day : request.days()) {
            if (!seen.add(day.dayOfWeek())) {
                throw new BadRequestException("Duplicate day: " + day.dayOfWeek());
            }
            if (!day.closeTime().isAfter(day.openTime())) {
                throw new BadRequestException("closeTime must be after openTime for " + day.dayOfWeek());
            }
        }

        workingHoursRepository.deleteByResourceId(resourceId);
        workingHoursRepository.flush(); // run the DELETE before the INSERTs (unique constraint)

        List<WorkingHours> rows = new ArrayList<>();
        for (WorkingDayDTO day : request.days()) {
            WorkingHours hours = new WorkingHours();
            hours.setResourceId(resourceId);
            hours.setDayOfWeek(day.dayOfWeek().getValue());
            hours.setOpenTime(day.openTime());
            hours.setCloseTime(day.closeTime());
            rows.add(hours);
        }
        workingHoursRepository.saveAll(rows);

        return workingHoursRepository.findByResourceIdOrderByDayOfWeekAsc(resourceId)
                .stream().map(WorkingDayDTO::from).toList();
    }

    // ---------- blocked periods ----------

    @Transactional(readOnly = true)
    public List<BlockedPeriodResponseDTO> getBlockedPeriods(Long resourceId) {
        requireResource(resourceId);
        return blockedPeriodRepository.findByResourceIdOrderByStartDateAsc(resourceId)
                .stream().map(BlockedPeriodResponseDTO::from).toList();
    }

    @Transactional
    public BlockedPeriodResponseDTO createBlockedPeriod(Long resourceId, BlockedPeriodRequestDTO request) {
        requireResource(resourceId);
        if (request.endDate().isBefore(request.startDate())) {
            throw new BadRequestException("endDate must be on or after startDate");
        }
        BlockedPeriod period = new BlockedPeriod();
        period.setResourceId(resourceId);
        period.setStartDate(request.startDate());
        period.setEndDate(request.endDate());
        period.setReason(request.reason());
        return BlockedPeriodResponseDTO.from(blockedPeriodRepository.save(period));
    }

    @Transactional
    public void deleteBlockedPeriod(Long resourceId, Long periodId) {
        requireResource(resourceId);
        BlockedPeriod period = blockedPeriodRepository.findByIdAndResourceId(periodId, resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Blocked period " + periodId + " not found"));
        blockedPeriodRepository.delete(period);
    }

    // ---------- rules used by bookings ----------

    public ZoneId organizationZone() {
        return organizationZone(currentUser.organizationId());
    }

    public ZoneId organizationZone(Long organizationId) {
        return organizationRepository.findById(organizationId)
                .map(organization -> ZoneId.of(organization.getTimeZone()))
                .orElse(ZoneOffset.UTC);
    }

    /** Throws 400 if the booking breaks the blocked periods or the working hours. */

    @Transactional(readOnly = true)
    public void assertBookable(Long resourceId, Instant start, Instant end) {
        assertBookable(currentUser.organizationId(), resourceId, start, end);
    }

    @Transactional(readOnly = true)
    public void assertBookable(Long organizationId, Long resourceId, Instant start, Instant end) {
        ZoneId zone = organizationZone(organizationId);
        ZonedDateTime localStart = start.atZone(zone);
        ZonedDateTime localEnd = end.atZone(zone);
        LocalDate firstDate = localStart.toLocalDate();
        LocalDate lastDate = localEnd.minusNanos(1).toLocalDate();

        if (blockedPeriodRepository.existsByResourceIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                resourceId, lastDate, firstDate)) {
            throw new BadRequestException("The resource is not available on the selected date");
        }

        List<WorkingHours> schedule = workingHoursRepository.findByResourceIdOrderByDayOfWeekAsc(resourceId);
        if (schedule.isEmpty()) {
            return; // no working hours configured: any time is allowed
        }

        if (!firstDate.equals(localEnd.toLocalDate())) {
            throw new BadRequestException("A booking must start and end on the same day");
        }
        WorkingHours day = schedule.stream()
                .filter(hours -> hours.getDayOfWeek() == localStart.getDayOfWeek().getValue())
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "The resource is closed on " + localStart.getDayOfWeek()));
        if (localStart.toLocalTime().isBefore(day.getOpenTime())
                || localEnd.toLocalTime().isAfter(day.getCloseTime())) {
            throw new BadRequestException("A booking must be within working hours "
                    + day.getOpenTime() + " - " + day.getCloseTime() + " (" + zone + ")");
        }
    }

    private void requireResource(Long resourceId) {
        resourceRepository.findByIdAndOrganizationId(resourceId, currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource " + resourceId + " not found"));
    }

    @Transactional(readOnly = true)
    public boolean hasWorkingHours(Long resourceId) {
        return workingHoursRepository.existsByResourceId(resourceId);
    }
}
