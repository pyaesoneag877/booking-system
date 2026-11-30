package com.example.bookingsystem.resource.repositories.tenant;

import com.example.bookingsystem.resource.entities.tenant.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    boolean existsBySlug(String slug);
}
