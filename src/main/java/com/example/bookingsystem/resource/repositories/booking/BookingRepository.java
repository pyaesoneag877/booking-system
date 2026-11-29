package com.example.bookingsystem.resource.repositories.booking;

import com.example.bookingsystem.resource.entities.booking.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface BookingRepository
        extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {
    Optional<Booking> findByIdAndOrganizationId(Long id, Long organizationId);
}