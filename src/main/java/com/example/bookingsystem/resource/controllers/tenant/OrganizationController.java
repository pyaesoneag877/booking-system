package com.example.bookingsystem.resource.controllers.tenant;

import com.example.bookingsystem.resource.dtos.tenant.OrganizationResponseDTO;
import com.example.bookingsystem.resource.dtos.tenant.TimeZoneRequestDTO;
import com.example.bookingsystem.resource.services.tenant.OrganizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/organization")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService service;

    @GetMapping
    public OrganizationResponseDTO get() {
        return service.get();
    }

    @PutMapping("/time-zone")
    public OrganizationResponseDTO updateTimeZone(@Valid @RequestBody TimeZoneRequestDTO request) {
        return service.updateTimeZone(request);
    }
}
