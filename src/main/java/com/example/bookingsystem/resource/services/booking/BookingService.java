package com.example.bookingsystem.resource.services.booking;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.booking.BookingRequestDTO;
import com.example.bookingsystem.resource.dtos.booking.BookingResponseDTO;
import com.example.bookingsystem.resource.entities.Resource;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.repositories.ResourceRepository;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import com.example.bookingsystem.resource.repositories.customer.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        booking.setStatus(BookingStatus.CONFIRMED);

        // saveAndFlush sends the INSERT now, so the database can reject an overlap right here
        return BookingResponseDTO.from(bookingRepository.saveAndFlush(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponseDTO> findAll(Long resourceId) {
        List<Booking> bookings = (resourceId == null)
                ? bookingRepository.findByOrganizationIdOrderByStartTimeAsc(DEFAULT_ORGANIZATION_ID)
                : bookingRepository.findByOrganizationIdAndResourceIdOrderByStartTimeAsc(
                DEFAULT_ORGANIZATION_ID, resourceId);
        return bookings.stream().map(BookingResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponseDTO findById(Long id) {
        return BookingResponseDTO.from(getOrThrow(id));
    }

    @Transactional
    public BookingResponseDTO cancel(Long id) {
        Booking booking = getOrThrow(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking is already cancelled");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BadRequestException("A completed booking cannot be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponseDTO.from(booking);
    }

    private Booking getOrThrow(Long id) {
        return bookingRepository.findByIdAndOrganizationId(id, DEFAULT_ORGANIZATION_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
    }

}
