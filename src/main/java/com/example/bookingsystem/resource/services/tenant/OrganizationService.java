package com.example.bookingsystem.resource.services.tenant;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.tenant.OrganizationResponseDTO;
import com.example.bookingsystem.resource.dtos.tenant.TimeZoneRequestDTO;
import com.example.bookingsystem.resource.entities.tenant.Organization;
import com.example.bookingsystem.resource.repositories.tenant.OrganizationRepository;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository repository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public OrganizationResponseDTO get() {
        return OrganizationResponseDTO.from(getOrThrow());
    }

    @Transactional
    public OrganizationResponseDTO updateTimeZone(TimeZoneRequestDTO request) {
        String timeZone = request.timeZone().trim();
        if (!ZoneId.getAvailableZoneIds().contains(timeZone)) {
            throw new BadRequestException("Unknown time zone: " + timeZone + " (example: Asia/Yangon)");
        }
        Organization organization = getOrThrow();
        organization.setTimeZone(timeZone);
        return OrganizationResponseDTO.from(organization);
    }

    private Organization getOrThrow() {
        return repository.findById(currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
    }
}
