package com.example.bookingsystem.resource.services.notification;

import com.example.bookingsystem.notification.BookingEvent;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.entities.customer.Customer;
import com.example.bookingsystem.resource.entities.resource.Resource;
import com.example.bookingsystem.resource.entities.tenant.Organization;
import com.example.bookingsystem.resource.enums.notification.BookingEventType;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import com.example.bookingsystem.resource.repositories.customer.CustomerRepository;
import com.example.bookingsystem.resource.repositories.resource.ResourceRepository;
import com.example.bookingsystem.resource.repositories.tenant.OrganizationRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class BookingNotificationService {

    private static final DateTimeFormatter DAY_AND_TIME =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

    private final BookingRepository bookingRepository;
    private final ResourceRepository resourceRepository;
    private final CustomerRepository customerRepository;
    private final OrganizationRepository organizationRepository;
    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public void send(BookingEvent event) {
        Booking booking = bookingRepository.findById(event.bookingId()).orElse(null);
        if (booking == null) {
            return;
        }
        Customer customer = customerRepository.findById(booking.getCustomerId()).orElse(null);
        Resource resource = resourceRepository.findById(booking.getResourceId()).orElse(null);
        Organization organization = organizationRepository.findById(booking.getOrganizationId()).orElse(null);
        if (customer == null || resource == null || organization == null) {
            return;
        }

        ZoneId zone = ZoneId.of(organization.getTimeZone());
        ZonedDateTime start = booking.getStartTime().atZone(zone);
        ZonedDateTime end = booking.getEndTime().atZone(zone);
        String link = frontendUrl + "/b/" + organization.getSlug() + "/booking/" + booking.getPublicToken();

        String body = """
                Hello %s,

                %s

                Business: %s
                Booking:  %s
                When:     %s - %s (%s)
                Status:   %s

                View or cancel your booking:
                %s

                %s
                """.formatted(
                customer.getFullName(),
                intro(event.type(), organization.getName()),
                organization.getName(),
                resource.getName(),
                start.format(DAY_AND_TIME),
                end.format(TIME_ONLY),
                zone.getId(),
                booking.getStatus(),
                link,
                organization.getName());

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(customer.getEmail());
        message.setSubject(subject(event.type()));
        message.setText(body);
        mailSender.send(message);
    }

    private String subject(BookingEventType type) {
        return switch (type) {
            case REMINDER -> "Reminder: your booking is coming up";
            case CREATED -> "We received your booking request";
            case CONFIRMED -> "Your booking is confirmed";
            case CANCELLED -> "Your booking was cancelled";
            case RESCHEDULED -> "Your booking was rescheduled";
        };
    }

    private String intro(BookingEventType type, String businessName) {
        return switch (type) {
            case REMINDER -> "This is a friendly reminder about your upcoming booking.";
            case CREATED -> "We received your booking request. " + businessName + " will confirm it soon.";
            case CONFIRMED -> "Good news: your booking is confirmed.";
            case CANCELLED -> "Your booking has been cancelled.";
            case RESCHEDULED -> "Your booking has been moved to a new time. Please check the details below.";
        };
    }
}
