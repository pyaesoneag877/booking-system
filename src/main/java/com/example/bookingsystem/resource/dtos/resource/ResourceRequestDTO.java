package com.example.bookingsystem.resource.dtos.resource;

import com.example.bookingsystem.resource.enums.ResourceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResourceRequestDTO (
    @NotBlank(message = "name is required")
    @Size(max = 150, message = "name must be at most 150 characters")
    String name,

    @NotNull(message = "type is required")
    ResourceType type,

    @Size(max = 500, message = "description must be at most 500 characters")
    String description,

    @Min(value = 1, message = "capacity must be at least 1")
    Integer capacity
    ){
}
