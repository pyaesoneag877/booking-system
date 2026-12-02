package com.example.bookingsystem.resource.dtos.pubicapi;

import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.enums.ResourceType;

public record PublicResourceResponseDTO(
        Long id,
        String name,
        ResourceType type,
        String description,
        Integer capacity
) {
    public static PublicResourceResponseDTO from(Resource resource) {
        return new PublicResourceResponseDTO(
                resource.getId(),
                resource.getName(),
                resource.getType(),
                resource.getDescription(),
                resource.getCapacity());
    }
}
