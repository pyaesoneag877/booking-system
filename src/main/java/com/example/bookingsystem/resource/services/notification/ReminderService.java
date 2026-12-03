package com.example.bookingsystem.resource.services.notification;

import com.example.bookingsystem.notification.BookingEvent;
import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;
import com.example.bookingsystem.resource.enums.notification.BookingEventType;
import com.example.bookingsystem.resource.repositories.booking.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderService {

    private static final int BATCH_SIZE = 100;

    private final BookingRepository bookingRepository;
    private final BookingNotificationService notificationService;

    @Value("${app.reminders.hours-before:24}")
    private long hoursBefore;

    /** Sends the reminders that are due. Returns how many emails were sent. */
    public int sendDueReminders() {
        Instant now = Instant.now();
        Duration lead = Duration.ofHours(hoursBefore);
        List<Booking> due = bookingRepository.findDueForReminder(
                BookingStatus.CONFIRMED, now, now.plus(lead), PageRequest.of(0, BATCH_SIZE));

        int sent = 0;
        for (Booking booking : due) {
            // claim first: only one instance can win, so nobody gets two reminders
            if (bookingRepository.claimReminder(booking.getId(), now) == 0) {
                continue;
            }
            boolean bookedInAdvance = !booking.getCreatedAt().isAfter(booking.getStartTime().minus(lead));
            if (!bookedInAdvance) {
                continue; // booked inside the reminder window: the customer was just told about it
            }
            try {
                notificationService.send(new BookingEvent(booking.getId(), BookingEventType.REMINDER));
                sent++;
            } catch (Exception ex) {
                log.warn("Could not send reminder for booking {}: {}", booking.getId(), ex.getMessage());
            }
        }
        if (sent > 0) {
            log.info("Sent {} booking reminder(s)", sent);
        }
        return sent;
    }
}
