package com.example.bookingsystem.resource.repositories.user;

import com.example.bookingsystem.resource.entities.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    List<AppUser> findByOrganizationIdOrderByFullNameAsc(Long organizationId);

    Optional<AppUser> findByIdAndOrganizationId(Long id, Long organizationId);
}
