package com.example.bookingsystem.resource.services.booking;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.domain.BookingSpecifications;
import com.example.bookingsystem.resource.dtos.booking.BookingRequestDTO;
import com.example.bookingsystem.resource.dtos.booking.BookingResponseDTO;
import com.example.bookingsystem.resource.dtos.booking.RescheduleRequestDTO;
import com.example.bookingsystem.resource.dtos.pagination.PageResponse;
import com.example.bookingsystem.resource.entities.Resource;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.repositories.ResourceRepository;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import com.example.bookingsystem.resource.repositories.customer.CustomerRepository;
import lombok.RequiredArgsConstructor;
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
    private static final Long DEFAULT_ORGANIZATION_ID = 1L;

    private final BookingRepository bookingRepository;
    private final ResourceRepository resourceRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public BookingResponseDTO create(BookingRequestDTO request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }

        Resource resource = resourceRepository
                .findByIdAndOrganizationId(request.resourceId(), DEFAULT_ORGANIZATION_ID)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Resource " + request.resourceId() + " not found"));
        if (!resource.isActive()) {
            throw new BadRequestException("Resource " + resource.getId() + " is not active");
        }

        customerRepository.findByIdAndOrganizationId(request.customerId(), DEFAULT_ORGANIZATION_ID)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer " + request.customerId() + " not found"));

        Booking booking = new Booking();
        booking.setOrganizationId(DEFAULT_ORGANIZATION_ID);
        booking.setResourceId(request.resourceId());
        booking.setCustomerId(request.customerId());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setNotes(request.notes());
        booking.setStatus(BookingStatus.PENDING);

        // saveAndFlush sends the INSERT now, so the database can reject an overlap right here
        return BookingResponseDTO.from(bookingRepository.saveAndFlush(booking));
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
                BookingSpecifications.search(DEFAULT_ORGANIZATION_ID, resourceId, customerId, status, from, to),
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
        booking.setStatus(target);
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
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        // flush now, so the database can reject an overlap right here (409)
        return BookingResponseDTO.from(bookingRepository.saveAndFlush(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponseDTO findById(Long id) {
        return BookingResponseDTO.from(getOrThrow(id));
    }

    private Booking getOrThrow(Long id) {
        return bookingRepository.findByIdAndOrganizationId(id, DEFAULT_ORGANIZATION_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
    }

}
