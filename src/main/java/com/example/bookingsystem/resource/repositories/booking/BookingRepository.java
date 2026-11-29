package com.example.bookingsystem.resource.repositories.booking;

import com.example.bookingsystem.resource.entities.booking.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByOrganizationIdOrderByStartTimeAsc(Long organizationId);

    List<Booking> findByOrganizationIdAndResourceIdOrderByStartTimeAsc(Long organizationId, Long resourceId);

    Optional<Booking> findByIdAndOrganizationId(Long id, Long organizationId);
}