package com.example.bookingsystem.resource.controllers.booking;

import com.example.bookingsystem.resource.dtos.booking.BookingRequestDTO;
import com.example.bookingsystem.resource.dtos.booking.BookingResponseDTO;
import com.example.bookingsystem.resource.services.booking.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponseDTO create(@Valid @RequestBody BookingRequestDTO request) {
        return service.create(request);
    }

    @GetMapping
    public List<BookingResponseDTO> findAll(
            @RequestParam(name = "resourceId", required = false) Long resourceId) {
        return service.findAll(resourceId);
    }

    @GetMapping("/{id}")
    public BookingResponseDTO findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponseDTO cancel(@PathVariable("id") Long id) {
        return service.cancel(id);
    }
}
