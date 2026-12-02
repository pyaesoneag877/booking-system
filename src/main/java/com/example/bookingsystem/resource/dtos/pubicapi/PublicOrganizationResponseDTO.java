package com.example.bookingsystem.resource.dtos.pubicapi;

import com.example.bookingsystem.resource.entities.tenant.Organization;

public record PublicOrganizationResponseDTO(
        String name,
        String slug,
        String timeZone
) {
    public static PublicOrganizationResponseDTO from(Organization organization) {
        return new PublicOrganizationResponseDTO(
                organization.getName(),
                organization.getSlug(),
                organization.getTimeZone());
    }
}
