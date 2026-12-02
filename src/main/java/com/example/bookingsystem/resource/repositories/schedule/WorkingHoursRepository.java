package com.example.bookingsystem.resource.repositories.schedule;

import com.example.bookingsystem.resource.entities.schedule.WorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {

    List<WorkingHours> findByResourceIdOrderByDayOfWeekAsc(Long resourceId);

    Optional<WorkingHours> findByResourceIdAndDayOfWeek(Long resourceId, int dayOfWeek);

    void deleteByResourceId(Long resourceId);

    boolean existsByResourceId(Long resourceId);
}
