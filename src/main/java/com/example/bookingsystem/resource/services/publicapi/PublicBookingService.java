package com.example.bookingsystem.resource.services.publicapi;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ConflictException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.notification.BookingEvent;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicBookingRequestDTO;
import com.example.bookingsystem.resource.dtos.pubicapi.PublicBookingResponseDTO;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.entities.customer.Customer;
import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.entities.tenant.Organization;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.enums.notification.BookingEventType;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import com.example.bookingsystem.resource.repositories.customer.CustomerRepository;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.services.schedule.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PublicBookingService {

    private static final int MAX_DAYS_AHEAD = 180;
    private static final int MAX_UPCOMING_BOOKINGS_PER_CUSTOMER = 5;
    private static final List<BookingStatus> OPEN_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final PublicService publicService;
    private final ResourceRepository resourceRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final ScheduleService scheduleService;

    private final ApplicationEventPublisher events;

    @Transactional
    public PublicBookingResponseDTO create(String slug, PublicBookingRequestDTO request) {
        Organization organization = publicService.requireOrganization(slug);
        Long organizationId = organization.getId();

        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (request.startTime().isAfter(Instant.now().plus(MAX_DAYS_AHEAD, ChronoUnit.DAYS))) {
            throw new BadRequestException("Bookings can be made at most " + MAX_DAYS_AHEAD + " days ahead");
        }

        Resource resource = resourceRepository
                .findByIdAndOrganizationIdAndActiveTrue(request.resourceId(), organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        if (!scheduleService.hasWorkingHours(resource.getId())) {
            throw new BadRequestException("This resource is not open for online booking");
        }
        scheduleService.assertBookable(organizationId, resource.getId(), request.startTime(), request.endTime());

        Customer customer = findOrCreateCustomer(organizationId, request);
        long upcoming = bookingRepository.countByOrganizationIdAndCustomerIdAndStatusInAndEndTimeAfter(
                organizationId, customer.getId(), OPEN_STATUSES, Instant.now());
        if (upcoming >= MAX_UPCOMING_BOOKINGS_PER_CUSTOMER) {
            throw new ConflictException("Too many upcoming bookings for this email address");
        }

        Booking booking = new Booking();
        booking.setOrganizationId(organizationId);
        booking.setResourceId(resource.getId());
        booking.setCustomerId(customer.getId());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setNotes(request.notes());
        booking.setStatus(BookingStatus.PENDING);

        // flush now, so the database can reject an overlap right here (409)
        bookingRepository.saveAndFlush(booking);
        events.publishEvent(new BookingEvent(booking.getId(), BookingEventType.CREATED));
        return PublicBookingResponseDTO.from(booking, resource.getName());
    }

    @Transactional(readOnly = true)
    public PublicBookingResponseDTO find(String slug, String reference) {
        return toResponse(getByReference(slug, reference));
    }

    @Transactional
    public PublicBookingResponseDTO cancel(String slug, String reference) {
        Booking booking = getByReference(slug, reference);
        if (!booking.getStatus().canTransitionTo(BookingStatus.CANCELLED)) {
            throw new BadRequestException("This booking can no longer be cancelled");
        }
        if (!booking.getStartTime().isAfter(Instant.now())) {
            throw new BadRequestException("A booking that has already started cannot be cancelled online");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        events.publishEvent(new BookingEvent(booking.getId(), BookingEventType.CANCELLED));
        return toResponse(booking);
    }

    private Booking getByReference(String slug, String reference) {
        Long organizationId = publicService.requireOrganization(slug).getId();
        return bookingRepository.findByPublicTokenAndOrganizationId(reference, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
    }

    private PublicBookingResponseDTO toResponse(Booking booking) {
        String resourceName = resourceRepository.findById(booking.getResourceId())
                .map(Resource::getName)
                .orElse("");
        return PublicBookingResponseDTO.from(booking, resourceName);
    }

    /** An existing customer (same email) is reused and left unchanged. */
    private Customer findOrCreateCustomer(Long organizationId, PublicBookingRequestDTO request) {
        String email = request.customerEmail().trim().toLowerCase();
        return customerRepository.findByOrganizationIdAndEmail(organizationId, email)
                .orElseGet(() -> {
                    Customer customer = new Customer();
                    customer.setOrganizationId(organizationId);
                    customer.setFullName(request.customerName().trim());
                    customer.setEmail(email);
                    customer.setPhone(request.customerPhone());
                    return customerRepository.save(customer);
                });
    }
}
