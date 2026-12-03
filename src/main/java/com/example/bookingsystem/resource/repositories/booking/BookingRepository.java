package com.example.bookingsystem.resource.repositories.booking;

import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository
        extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    @Query("""
            select b from Booking b
            where b.resourceId = :resourceId
              and b.status in :statuses
              and b.startTime < :to
              and b.endTime > :from
            order by b.startTime
            """)
    List<Booking> findBlocking(@Param("resourceId") Long resourceId,
                               @Param("statuses") Collection<BookingStatus> statuses,
                               @Param("from") Instant from,
                               @Param("to") Instant to);

    Optional<Booking> findByPublicTokenAndOrganizationId(String publicToken, Long organizationId);

    long countByOrganizationIdAndCustomerIdAndStatusInAndEndTimeAfter(
            Long organizationId, Long customerId, Collection<BookingStatus> statuses, Instant after);

    @Query("""
            select b from Booking b
            where b.status = :status
              and b.reminderProcessedAt is null
              and b.startTime > :now
              and b.startTime <= :until
            order by b.startTime
            """)
    List<Booking> findDueForReminder(@Param("status") BookingStatus status,
                                     @Param("now") Instant now,
                                     @Param("until") Instant until,
                                     Pageable pageable);

    @Transactional
    @Modifying
    @Query("update Booking b set b.reminderProcessedAt = :now where b.id = :id and b.reminderProcessedAt is null")
    int claimReminder(@Param("id") Long id, @Param("now") Instant now);

    Optional<Booking> findByIdAndOrganizationId(Long id, Long organizationId);
}