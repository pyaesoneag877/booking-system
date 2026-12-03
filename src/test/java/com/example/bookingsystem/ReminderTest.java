package com.example.bookingsystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.example.bookingsystem.resource.services.notification.ReminderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;


class ReminderTest extends AbstractIntegrationTest {

    @Autowired
    private ReminderService reminderService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private record Booked(String email, long bookingId) {
    }

    private Booked book(String organizationName, boolean confirm) throws Exception {
        String token = registerAndLogin(organizationName);
        long resourceId = createResource(token, "Reminder Room");
        String email = uniqueEmail();
        long customerId = createAndGetId(token, "/api/customers",
                "{\"fullName\":\"Remind Me\",\"email\":\"%s\"}".formatted(email));
        Instant start = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        long bookingId = createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId, start, start.plus(1, ChronoUnit.HOURS)));
        if (confirm) {
            authPost(token, "/api/bookings/" + bookingId + "/confirm", "").andExpect(status().isOk());
        }
        return new Booked(email, bookingId);
    }

    /** Moves the booking to start in 5 hours, as if it had been made days ago (or just now). */
    private void startSoon(long bookingId, boolean bookedDaysAgo) {
        String created = bookedDaysAgo ? "now() - interval '3 days'" : "now()";
        jdbcTemplate.update("update booking set start_time = now() + interval '5 hours', "
                + "end_time = now() + interval '6 hours', created_at = " + created + " where id = ?", bookingId);
    }

    private List<SimpleMailMessage> reminderMails(String email) {
        return mailsTo(email).stream()
                .filter(message -> message.getSubject() != null && message.getSubject().startsWith("Reminder"))
                .toList();
    }

    @Test
    void confirmedBookingGetsExactlyOneReminder() throws Exception {
        Booked booked = book("Reminder Org", true);
        startSoon(booked.bookingId(), true);

        reminderService.sendDueReminders();
        assertThat(reminderMails(booked.email())).hasSize(1);
        assertThat(reminderMails(booked.email()).get(0).getSubject())
                .isEqualTo("Reminder: your booking is coming up");

        reminderService.sendDueReminders();
        assertThat(reminderMails(booked.email())).hasSize(1);
    }

    @Test
    void bookingMadeInsideTheWindowGetsNoReminder() throws Exception {
        Booked booked = book("Late Booking Org", true);
        startSoon(booked.bookingId(), false);

        reminderService.sendDueReminders();
        assertThat(reminderMails(booked.email())).isEmpty();
    }

    @Test
    void unconfirmedBookingGetsNoReminder() throws Exception {
        Booked booked = book("Pending Org", false);
        startSoon(booked.bookingId(), true);

        reminderService.sendDueReminders();
        assertThat(reminderMails(booked.email())).isEmpty();
    }
}