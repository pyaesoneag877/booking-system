package com.example.bookingsystem.resource.repositories.schedule;

import com.example.bookingsystem.resource.entities.schedule.BlockedPeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BlockedPeriodRepository extends JpaRepository<BlockedPeriod, Long> {

    List<BlockedPeriod> findByResourceIdOrderByStartDateAsc(Long resourceId);

    Optional<BlockedPeriod> findByIdAndResourceId(Long id, Long resourceId);

    // true if any blocked period overlaps the dates firstDate..lastDate
    boolean existsByResourceIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long resourceId, LocalDate lastDate, LocalDate firstDate);
}
