package com.example.bookingsystem.resource.dtos.auth;

import com.example.bookingsystem.resource.entities.user.AppUser;
import com.example.bookingsystem.resource.enums.UserRole;

public record UserResponseDTO(
        Long id,
        Long organizationId,
        String fullName,
        String email,
        UserRole role
) {
    public static UserResponseDTO from(AppUser user) {
        return new UserResponseDTO(
                user.getId(),
                user.getOrganizationId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole());
    }
}
