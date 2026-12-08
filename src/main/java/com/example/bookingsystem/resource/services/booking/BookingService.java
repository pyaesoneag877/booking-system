package com.example.bookingsystem.resource.services.booking;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.notification.BookingEvent;
import com.example.bookingsystem.resource.domain.BookingSpecifications;
import com.example.bookingsystem.resource.dtos.booking.BookingRequestDTO;
import com.example.bookingsystem.resource.dtos.booking.BookingResponseDTO;
import com.example.bookingsystem.resource.dtos.booking.RescheduleRequestDTO;
import com.example.bookingsystem.resource.dtos.pagination.PageResponse;
import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.enums.notification.BookingEventType;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import com.example.bookingsystem.resource.repositories.customer.CustomerRepository;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import com.example.bookingsystem.resource.services.schedule.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final CurrentUser currentUser;

    private final BookingRepository bookingRepository;
    private final ResourceRepository resourceRepository;
    private final CustomerRepository customerRepository;

    private final ScheduleService scheduleService;

    private final ApplicationEventPublisher events;

    @Transactional
    public BookingResponseDTO create(BookingRequestDTO request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }

        Resource resource = resourceRepository
                .findByIdAndOrganizationId(request.resourceId(), currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Resource " + request.resourceId() + " not found"));
        if (!resource.isActive()) {
            throw new BadRequestException("Resource " + resource.getId() + " is not active");
        }

        scheduleService.assertBookable(resource.getId(), request.startTime(), request.endTime());

        customerRepository.findByIdAndOrganizationId(request.customerId(), currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer " + request.customerId() + " not found"));

        Booking booking = new Booking();
        booking.setOrganizationId(currentUser.organizationId());
        booking.setResourceId(request.resourceId());
        booking.setCustomerId(request.customerId());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setNotes(request.notes());
        booking.setStatus(BookingStatus.PENDING);

        Booking saved = bookingRepository.saveAndFlush(booking);
        events.publishEvent(new BookingEvent(saved.getId(), BookingEventType.CREATED));
        return BookingResponseDTO.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponseDTO> search(Long resourceId, Long customerId, BookingStatus status,
                                                   Instant from, Instant to, int page, int size) {
        if (page < 0) {
            throw new BadRequestException("page must be 0 or greater");
        }
        if (from != null && to != null && !to.isAfter(from)) {
            throw new BadRequestException("'to' must be after 'from'");
        }
        int pageSize = Math.min(Math.max(size, 1), 100);

        Pageable pageable = PageRequest.of(page, pageSize, Sort.by("startTime").ascending());
        Page<Booking> result = bookingRepository.findAll(
                BookingSpecifications.search(currentUser.organizationId(), resourceId, customerId, status, from, to),
                pageable);
        return PageResponse.from(result.map(BookingResponseDTO::from));
    }

    @Transactional
    public BookingResponseDTO changeStatus(Long id, BookingStatus target) {
        Booking booking = getOrThrow(id);
        if (!booking.getStatus().canTransitionTo(target)) {
            throw new BadRequestException(
                    "Cannot change booking status from " + booking.getStatus() + " to " + target);
        }
        if (target == BookingStatus.NO_SHOW && booking.getStartTime().isAfter(Instant.now())) {
            throw new BadRequestException("A booking can only be marked as no-show after it has started");
        }
        booking.setStatus(target);
        if (target == BookingStatus.CONFIRMED) {
            events.publishEvent(new BookingEvent(booking.getId(), BookingEventType.CONFIRMED));
        } else if (target == BookingStatus.CANCELLED) {
            events.publishEvent(new BookingEvent(booking.getId(), BookingEventType.CANCELLED));
        }
        return BookingResponseDTO.from(booking);
    }

    @Transactional
    public BookingResponseDTO reschedule(Long id, RescheduleRequestDTO request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        Booking booking = getOrThrow(id);
        if (!booking.getStatus().isOpen()) {
            throw new BadRequestException("Only PENDING or CONFIRMED bookings can be rescheduled");
        }

        scheduleService.assertBookable(booking.getResourceId(), request.startTime(), request.endTime());

        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setReminderProcessedAt(null);
        Booking saved = bookingRepository.saveAndFlush(booking);
        events.publishEvent(new BookingEvent(saved.getId(), BookingEventType.RESCHEDULED));
        return BookingResponseDTO.from(saved);
    }

    @Transactional(readOnly = true)
    public BookingResponseDTO findById(Long id) {
        return BookingResponseDTO.from(getOrThrow(id));
    }

    private Booking getOrThrow(Long id) {
        return bookingRepository.findByIdAndOrganizationId(id, currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
    }

}
