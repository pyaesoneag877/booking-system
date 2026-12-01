package com.example.bookingsystem.resource.controllers.schedule;

import com.example.bookingsystem.resource.dtos.schedule.*;
import com.example.bookingsystem.resource.services.schedule.AvailabilityService;
import com.example.bookingsystem.resource.services.schedule.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/resources/{resourceId}")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final AvailabilityService availabilityService;

    @GetMapping("/working-hours")
    public List<WorkingDayDTO> getWorkingHours(@PathVariable("resourceId") Long resourceId) {
        return scheduleService.getWorkingHours(resourceId);
    }

    @PutMapping("/working-hours")
    public List<WorkingDayDTO> replaceWorkingHours(@PathVariable("resourceId") Long resourceId,
                                                @Valid @RequestBody WorkingHoursRequestDTO request) {
        return scheduleService.replaceWorkingHours(resourceId, request);
    }

    @GetMapping("/blocked-periods")
    public List<BlockedPeriodResponseDTO> getBlockedPeriods(@PathVariable("resourceId") Long resourceId) {
        return scheduleService.getBlockedPeriods(resourceId);
    }

    @PostMapping("/blocked-periods")
    @ResponseStatus(HttpStatus.CREATED)
    public BlockedPeriodResponseDTO createBlockedPeriod(@PathVariable("resourceId") Long resourceId,
                                                     @Valid @RequestBody BlockedPeriodRequestDTO request) {
        return scheduleService.createBlockedPeriod(resourceId, request);
    }

    @DeleteMapping("/blocked-periods/{periodId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBlockedPeriod(@PathVariable("resourceId") Long resourceId,
                                    @PathVariable("periodId") Long periodId) {
        scheduleService.deleteBlockedPeriod(resourceId, periodId);
    }

    @GetMapping("/availability")
    public AvailabilityResponseDTO availability(
            @PathVariable("resourceId") Long resourceId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "durationMinutes", defaultValue = "60") int durationMinutes,
            @RequestParam(name = "stepMinutes", defaultValue = "30") int stepMinutes) {
        return availabilityService.availability(resourceId, date, durationMinutes, stepMinutes);
    }
}
