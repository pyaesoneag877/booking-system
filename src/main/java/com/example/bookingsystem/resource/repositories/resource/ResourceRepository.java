package com.example.bookingsystem.resource.repositories.resource;

import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.enums.ResourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findByOrganizationIdOrderByNameAsc(Long organizationId);
    List<Resource> findByOrganizationIdAndTypeOrderByNameAsc(Long organizationId, ResourceType type);
    Optional<Resource> findByIdAndOrganizationId(Long id, Long organizationId);

    List<Resource> findByOrganizationIdAndActiveTrueOrderByNameAsc(Long organizationId);

    List<Resource> findByOrganizationIdAndActiveTrueAndTypeOrderByNameAsc(Long organizationId, ResourceType type);

    Optional<Resource> findByIdAndOrganizationIdAndActiveTrue(Long id, Long organizationId);
}
