package com.example.bookingsystem.resource.controllers.resource;

import com.example.bookingsystem.resource.dtos.resource.ResourceRequestDTO;
import com.example.bookingsystem.resource.dtos.resource.ResourceResponseDTO;
import com.example.bookingsystem.resource.enums.ResourceType;
import com.example.bookingsystem.resource.services.resource.ResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponseDTO create(@Valid @RequestBody ResourceRequestDTO request) {
        return service.create(request);
    }

    @GetMapping
    public List<ResourceResponseDTO> findAll(
            @RequestParam(name = "type", required = false) ResourceType type
    ) {
        return service.findAll(type);
    }

    @GetMapping("/{id}")
    public ResourceResponseDTO findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public ResourceResponseDTO update(@PathVariable("id") Long id,
                                      @Valid @RequestBody ResourceRequestDTO request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
