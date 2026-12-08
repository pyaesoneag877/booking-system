package com.example.bookingsystem.resource.controllers.booking;

import com.example.bookingsystem.resource.dtos.booking.BookingRequestDTO;
import com.example.bookingsystem.resource.dtos.booking.BookingResponseDTO;
import com.example.bookingsystem.resource.dtos.booking.RescheduleRequestDTO;
import com.example.bookingsystem.resource.dtos.pagination.PageResponse;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.services.booking.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponseDTO create(@Valid @RequestBody BookingRequestDTO request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public BookingResponseDTO findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @GetMapping
    public PageResponse<BookingResponseDTO> search(
            @RequestParam(name = "resourceId", required = false) Long resourceId,
            @RequestParam(name = "customerId", required = false) Long customerId,
            @RequestParam(name = "status", required = false) BookingStatus status,
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.search(resourceId, customerId, status, from, to, page, size);
    }

    @PostMapping("/{id}/confirm")
    public BookingResponseDTO confirm(@PathVariable("id") Long id) {
        return service.changeStatus(id, BookingStatus.CONFIRMED);
    }

    @PostMapping("/{id}/complete")
    public BookingResponseDTO complete(@PathVariable("id") Long id) {
        return service.changeStatus(id, BookingStatus.COMPLETED);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponseDTO cancel(@PathVariable("id") Long id) {
        return service.changeStatus(id, BookingStatus.CANCELLED);
    }

    @PostMapping("/{id}/no-show")
    public BookingResponseDTO noShow(@PathVariable("id") Long id) {
        return service.changeStatus(id, BookingStatus.NO_SHOW);
    }

    @PutMapping("/{id}/reschedule")
    public BookingResponseDTO reschedule(@PathVariable("id") Long id,
                                      @Valid @RequestBody RescheduleRequestDTO request) {
        return service.reschedule(id, request);
    }
}
