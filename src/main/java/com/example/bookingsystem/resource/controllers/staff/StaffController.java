package com.example.bookingsystem.resource.controllers.staff;

import com.example.bookingsystem.resource.dtos.staff.StaffCreateRequestDTO;
import com.example.bookingsystem.resource.dtos.staff.StaffResponseDTO;
import com.example.bookingsystem.resource.services.staff.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponseDTO create(@Valid @RequestBody StaffCreateRequestDTO request) {
        return service.create(request);
    }

    @GetMapping
    public List<StaffResponseDTO> findAll() {
        return service.findAll();
    }

    @PutMapping("/{id}/disable")
    public StaffResponseDTO disable(@PathVariable("id") Long id) {
        return service.setEnabled(id, false);
    }

    @PutMapping("/{id}/enable")
    public StaffResponseDTO enable(@PathVariable("id") Long id) {
        return service.setEnabled(id, true);
    }
}
