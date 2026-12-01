package com.example.bookingsystem.resource.dtos.resource;

import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.enums.ResourceType;

import java.time.Instant;

public record ResourceResponseDTO (
        Long id,
        String name,
        ResourceType type,
        String description,
        Integer capacity,
        boolean active,
        Instant createdAt,
        Instant updatedAt
){
    public static ResourceResponseDTO from(Resource resource) {
        return new ResourceResponseDTO(
                resource.getId(),
                resource.getName(),
                resource.getType(),
                resource.getDescription(),
                resource.getCapacity(),
                resource.isActive(),
                resource.getCreatedAt(),
                resource.getUpdatedAt());
    }
}
