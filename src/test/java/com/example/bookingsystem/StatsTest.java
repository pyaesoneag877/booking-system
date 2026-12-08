package com.example.bookingsystem;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

class StatsTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long organizationId(String token) throws Exception {
        MvcResult result = authGet(token, "/api/organization").andExpect(status().isOk()).andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    /** Inserts a one-hour booking that started hoursAgo hours ago (the API only accepts future bookings). */
    private void insertPastBooking(long organizationId, long resourceId, long customerId,
                                   int hoursAgo, String status) {
        jdbcTemplate.update("""
                insert into booking (organization_id, resource_id, customer_id, start_time, end_time,
                                     status, public_token)
                values (?, ?, ?, date_trunc('hour', now()) - make_interval(hours => ?),
                        date_trunc('hour', now()) - make_interval(hours => ?), ?, gen_random_uuid()::text)
                """, organizationId, resourceId, customerId, hoursAgo, hoursAgo - 1, status);
    }

    @Test
    void dashboardCountsBookingsAndRates() throws Exception {
        String token = registerAndLogin("Stats Org");
        long orgId = organizationId(token);
        long resourceId = createResource(token, "Stats Room");
        long customerId = createCustomer(token);
        insertPastBooking(orgId, resourceId, customerId, 30, "COMPLETED");
        insertPastBooking(orgId, resourceId, customerId, 29, "COMPLETED");
        insertPastBooking(orgId, resourceId, customerId, 28, "COMPLETED");
        insertPastBooking(orgId, resourceId, customerId, 27, "NO_SHOW");
        insertPastBooking(orgId, resourceId, customerId, 26, "CANCELLED");

        authGet(token, "/api/stats/dashboard")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").value(5))
                .andExpect(jsonPath("$.summary.active").value(4))
                .andExpect(jsonPath("$.summary.noShow").value(1))
                .andExpect(jsonPath("$.summary.noShowRatePercent").value(25.0))
                .andExpect(jsonPath("$.summary.cancellationRatePercent").value(20.0))
                .andExpect(jsonPath("$.byStatus.COMPLETED").value(3))
                .andExpect(jsonPath("$.daily.length()").value(30))
                .andExpect(jsonPath("$.byHour.length()").value(24))
                .andExpect(jsonPath("$.topResources[0].name").value("Stats Room"))
                .andExpect(jsonPath("$.topResources[0].bookings").value(4));
    }

    @Test
    void emptyDashboardHasNoRates() throws Exception {
        String token = registerAndLogin("Empty Stats Org");

        authGet(token, "/api/stats/dashboard")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").value(0))
                .andExpect(jsonPath("$.summary.noShowRatePercent").doesNotExist())
                .andExpect(jsonPath("$.topResources.length()").value(0));
    }

    @Test
    void invalidRangeIsRejectedAndStaffCannotSeeTheDashboard() throws Exception {
        String owner = registerAndLogin("Stats Rules Org");
        authGet(owner, "/api/stats/dashboard?from=2026-12-10&to=2026-12-01")
                .andExpect(status().isBadRequest());

        String staffEmail = uniqueEmail();
        authPost(owner, "/api/staff", """
                {"fullName":"Staff","email":"%s","password":"%s"}
                """.formatted(staffEmail, PASSWORD)).andExpect(status().isCreated());
        authGet(login(staffEmail, PASSWORD), "/api/stats/dashboard").andExpect(status().isForbidden());
    }

    @Test
    void noShowCanOnlyBeSetAfterTheBookingStarted() throws Exception {
        String token = registerAndLogin("No Show Org");
        long resourceId = createResource(token, "No Show Room");
        long customerId = createCustomer(token);
        Instant start = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        long bookingId = createAndGetId(token, "/api/bookings",
                bookingJson(resourceId, customerId, start, start.plus(1, ChronoUnit.HOURS)));

        authPost(token, "/api/bookings/" + bookingId + "/no-show", "")
                .andExpect(status().isBadRequest());          // still PENDING
        authPost(token, "/api/bookings/" + bookingId + "/confirm", "")
                .andExpect(status().isOk());
        authPost(token, "/api/bookings/" + bookingId + "/no-show", "")
                .andExpect(status().isBadRequest());          // not started yet

        jdbcTemplate.update("update booking set start_time = now() - interval '2 hours', "
                + "end_time = now() - interval '1 hour' where id = ?", bookingId);

        authPost(token, "/api/bookings/" + bookingId + "/no-show", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NO_SHOW"));
        authPost(token, "/api/bookings/" + bookingId + "/confirm", "")
                .andExpect(status().isBadRequest());          // NO_SHOW is final
    }
}