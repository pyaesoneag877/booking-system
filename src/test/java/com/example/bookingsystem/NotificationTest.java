package com.example.bookingsystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mail.SimpleMailMessage;

class NotificationTest extends AbstractIntegrationTest {

    /** All emails the mock mail sender received for one address. */
    private List<SimpleMailMessage> mailsTo(String email) {
        return Mockito.mockingDetails(mailSender).getInvocations().stream()
                .filter(invocation -> invocation.getMethod().getName().equals("send"))
                .map(invocation -> invocation.getArguments()[0])
                .filter(SimpleMailMessage.class::isInstance)
                .map(SimpleMailMessage.class::cast)
                .filter(message -> message.getTo() != null && Arrays.asList(message.getTo()).contains(email))
                .toList();
    }

    @Test
    void customerReceivesEmailsForTheBookingLifecycle() throws Exception {
        String token = registerAndLogin("Mail Org");
        long resourceId = createResource(token, "Mail Room");
        String email = uniqueEmail();
        long customerId = createAndGetId(token, "/api/customers",
                "{\"fullName\":\"Mail Customer\",\"email\":\"%s\"}".formatted(email));

        Instant start = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        long bookingId = createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId, start, start.plus(1, ChronoUnit.HOURS)));

        authPost(token, "/api/bookings/" + bookingId + "/confirm", "").andExpect(status().isOk());
        authPost(token, "/api/bookings/" + bookingId + "/cancel", "").andExpect(status().isOk());

        await().atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(mailsTo(email)).hasSize(3));

        List<SimpleMailMessage> messages = mailsTo(email);
        assertThat(messages)
                .extracting(SimpleMailMessage::getSubject)
                .containsExactlyInAnyOrder(
                        "We received your booking request",
                        "Your booking is confirmed",
                        "Your booking was cancelled");
        assertThat(messages.get(0).getText()).contains("Mail Org").contains("Mail Room").contains("/b/");
    }

    @Test
    void failedBookingSendsNoEmail() throws Exception {
        String token = registerAndLogin("No Mail Org");
        long resourceId = createResource(token, "Busy Room");
        String firstEmail = uniqueEmail();
        String secondEmail = uniqueEmail();
        long firstCustomer = createAndGetId(token, "/api/customers",
                "{\"fullName\":\"First\",\"email\":\"%s\"}".formatted(firstEmail));
        long secondCustomer = createAndGetId(token, "/api/customers",
                "{\"fullName\":\"Second\",\"email\":\"%s\"}".formatted(secondEmail));

        Instant start = Instant.now().plus(11, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, firstCustomer, start, start.plus(1, ChronoUnit.HOURS)));
        authPost(token, "/api/bookings",
                bookingJson(resourceId, secondCustomer, start, start.plus(1, ChronoUnit.HOURS)))
                .andExpect(status().isConflict());

        // the first customer's email proves the async listener works; the second must stay empty
        await().atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(mailsTo(firstEmail)).hasSize(1));
        assertThat(mailsTo(secondEmail)).isEmpty();
    }
}