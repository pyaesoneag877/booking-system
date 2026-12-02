package com.example.bookingsystem.resource.services.publicapi;

import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicOrganizationResponseDTO;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicResourceResponseDTO;
import com.example.bookingsystem.resource.dtos.schedule.AvailabilityResponseDTO;
import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.entities.tenant.Organization;
import com.example.bookingsystem.resource.enums.ResourceType;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.repositories.tenant.OrganizationRepository;
import com.example.bookingsystem.resource.services.schedule.AvailabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PublicService {

    private final OrganizationRepository organizationRepository;
    private final ResourceRepository resourceRepository;
    private final AvailabilityService availabilityService;

    @Transactional(readOnly = true)
    public Organization requireOrganization(String slug) {
        return organizationRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
    }

    @Transactional(readOnly = true)
    public PublicOrganizationResponseDTO organization(String slug) {
        return PublicOrganizationResponseDTO.from(requireOrganization(slug));
    }

    @Transactional(readOnly = true)
    public List<PublicResourceResponseDTO> resources(String slug, ResourceType type) {
        Long organizationId = requireOrganization(slug).getId();
        List<Resource> resources = (type == null)
                ? resourceRepository.findByOrganizationIdAndActiveTrueOrderByNameAsc(organizationId)
                : resourceRepository.findByOrganizationIdAndActiveTrueAndTypeOrderByNameAsc(organizationId, type);
        return resources.stream().map(PublicResourceResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public AvailabilityResponseDTO availability(String slug, Long resourceId, LocalDate date,
                                                int durationMinutes, int stepMinutes) {
        Long organizationId = requireOrganization(slug).getId();
        return availabilityService.availability(organizationId, resourceId, date, durationMinutes, stepMinutes);
    }
}
