package com.example.bookingsystem.resource.dtos.tenant;

import com.example.bookingsystem.resource.entities.tenant.Organization;

public record OrganizationResponseDTO(
        Long id,
        String name,
        String slug,
        String timeZone
) {
    public static OrganizationResponseDTO from(Organization organization) {
        return new OrganizationResponseDTO(
                organization.getId(),
                organization.getName(),
                organization.getSlug(),
                organization.getTimeZone());
    }
}
