package com.example.bookingsystem.resource.services.notification;

import com.example.bookingsystem.notification.BookingEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEmailListener {

    private final BookingNotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBookingEvent(BookingEvent event) {
        try {
            notificationService.send(event);
        } catch (Exception ex) {
            // an email problem must never affect the booking itself
            log.warn("Could not send {} email for booking {}: {}",
                    event.type(), event.bookingId(), ex.getMessage());
        }
    }
}
