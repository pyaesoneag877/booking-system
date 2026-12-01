package com.example.bookingsystem.resource.dtos.staff;

import com.example.bookingsystem.resource.entities.user.AppUser;
import com.example.bookingsystem.resource.enums.UserRole;

import java.time.Instant;

public record StaffResponseDTO(
        Long id,
        String fullName,
        String email,
        UserRole role,
        boolean enabled,
        Instant createdAt
) {
    public static StaffResponseDTO from(AppUser user) {
        return new StaffResponseDTO(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt());
    }
}
