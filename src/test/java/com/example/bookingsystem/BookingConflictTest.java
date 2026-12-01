package com.example.bookingsystem;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

class BookingConflictTest extends AbstractIntegrationTest {

    private final Instant base = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);

    @Test
    void overlappingBookingIsRejected() throws Exception {
        String token = registerAndLogin("Overlap Org");
        long resourceId = createResource(token, "Room A");
        long customerId = createCustomer(token);

        createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId, base, base.plus(1, ChronoUnit.HOURS)));

        authPost(token, "/api/bookings",
                bookingJson(resourceId, customerId,
                        base.plus(30, ChronoUnit.MINUTES), base.plus(90, ChronoUnit.MINUTES)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    void backToBackBookingsAreAllowed() throws Exception {
        String token = registerAndLogin("Back To Back Org");
        long resourceId = createResource(token, "Room B");
        long customerId = createCustomer(token);

        createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId, base, base.plus(1, ChronoUnit.HOURS)));
        createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId,
                        base.plus(1, ChronoUnit.HOURS), base.plus(2, ChronoUnit.HOURS)));
    }

    @Test
    void cancellingFreesTheTimeSlot() throws Exception {
        String token = registerAndLogin("Cancel Org");
        long resourceId = createResource(token, "Room C");
        long customerId = createCustomer(token);
        String sameSlot = bookingJson(resourceId, customerId, base, base.plus(1, ChronoUnit.HOURS));

        long bookingId = createAndGetId(token, "/api/bookings", sameSlot);
        authPost(token, "/api/bookings", sameSlot).andExpect(status().isConflict());

        authPost(token, "/api/bookings/" + bookingId + "/cancel", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        authPost(token, "/api/bookings", sameSlot).andExpect(status().isCreated());
    }

    @Test
    void bookingStatusFollowsTheWorkflow() throws Exception {
        String token = registerAndLogin("Workflow Org");
        long resourceId = createResource(token, "Room D");
        long customerId = createCustomer(token);
        long bookingId = createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId, base, base.plus(1, ChronoUnit.HOURS)));

        authPost(token, "/api/bookings/" + bookingId + "/complete", "")
                .andExpect(status().isBadRequest());          // PENDING cannot be completed
        authPost(token, "/api/bookings/" + bookingId + "/confirm", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        authPost(token, "/api/bookings/" + bookingId + "/complete", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}