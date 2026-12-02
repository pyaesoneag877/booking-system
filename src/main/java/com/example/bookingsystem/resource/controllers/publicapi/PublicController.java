package com.example.bookingsystem.resource.controllers.publicapi;

import com.example.bookingsystem.resource.dtos.pubicapi.PublicBookingRequestDTO;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicBookingResponseDTO;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicOrganizationResponseDTO;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicResourceResponseDTO;
import com.example.bookingsystem.resource.dtos.schedule.AvailabilityResponseDTO;
import com.example.bookingsystem.resource.enums.ResourceType;
import com.example.bookingsystem.resource.services.publicapi.PublicBookingService;
import com.example.bookingsystem.resource.services.publicapi.PublicService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/public/{slug}")
@RequiredArgsConstructor
public class PublicController {

    private final PublicService publicService;
    private final PublicBookingService bookingService;

    @GetMapping
    public PublicOrganizationResponseDTO organization(@PathVariable("slug") String slug) {
        return publicService.organization(slug);
    }

    @GetMapping("/resources")
    public List<PublicResourceResponseDTO> resources(
            @PathVariable("slug") String slug,
            @RequestParam(name = "type", required = false) ResourceType type) {
        return publicService.resources(slug, type);
    }

    @GetMapping("/resources/{resourceId}/availability")
    public AvailabilityResponseDTO availability(
            @PathVariable("slug") String slug,
            @PathVariable("resourceId") Long resourceId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "durationMinutes", defaultValue = "60") int durationMinutes,
            @RequestParam(name = "stepMinutes", defaultValue = "30") int stepMinutes) {
        return publicService.availability(slug, resourceId, date, durationMinutes, stepMinutes);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public PublicBookingResponseDTO createBooking(@PathVariable("slug") String slug,
                                                  @Valid @RequestBody PublicBookingRequestDTO request) {
        return bookingService.create(slug, request);
    }

    @GetMapping("/bookings/{reference}")
    public PublicBookingResponseDTO findBooking(@PathVariable("slug") String slug,
                                             @PathVariable("reference") String reference) {
        return bookingService.find(slug, reference);
    }

    @PostMapping("/bookings/{reference}/cancel")
    public PublicBookingResponseDTO cancelBooking(@PathVariable("slug") String slug,
                                               @PathVariable("reference") String reference) {
        return bookingService.cancel(slug, reference);
    }
}
