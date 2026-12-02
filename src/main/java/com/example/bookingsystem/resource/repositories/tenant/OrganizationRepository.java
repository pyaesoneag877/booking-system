package com.example.bookingsystem.resource.repositories.tenant;

import com.example.bookingsystem.resource.entities.tenant.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
