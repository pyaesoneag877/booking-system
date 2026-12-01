package com.example.bookingsystem;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

class AvailabilityTest extends AbstractIntegrationTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yangon");

    private final LocalDate date = LocalDate.now(ZONE).plusDays(10);

    private record Setup(String token, long resourceId, long customerId) {
    }

    /** A business in Yangon time with a resource open 09:00-12:00 every day. */
    private Setup setup(String organizationName) throws Exception {
        String token = registerAndLogin(organizationName);
        authPutJson(token, "/api/organization/time-zone", "{\"timeZone\":\"Asia/Yangon\"}")
                .andExpect(status().isOk());
        long resourceId = createResource(token, "Scheduled Room");
        long customerId = createCustomer(token);
        authPutJson(token, "/api/resources/" + resourceId + "/working-hours", allWeek("09:00", "12:00"))
                .andExpect(status().isOk());
        return new Setup(token, resourceId, customerId);
    }

    private String allWeek(String open, String close) {
        StringBuilder days = new StringBuilder();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (days.length() > 0) {
                days.append(",");
            }
            days.append("{\"dayOfWeek\":\"%s\",\"openTime\":\"%s\",\"closeTime\":\"%s\"}"
                    .formatted(day, open, close));
        }
        return "{\"days\":[" + days + "]}";
    }

    private Instant at(int hour, int minute) {
        return date.atTime(LocalTime.of(hour, minute)).atZone(ZONE).toInstant();
    }

    private String availabilityUrl(Setup s) {
        return "/api/resources/" + s.resourceId() + "/availability?date=" + date
                + "&durationMinutes=60&stepMinutes=60";
    }

    @Test
    void availabilityListsFreeSlotsAndSkipsBookedOnes() throws Exception {
        Setup s = setup("Availability Org");

        authGet(s.token(), availabilityUrl(s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("Asia/Yangon"))
                .andExpect(jsonPath("$.slots.length()").value(3));

        createAndGetId(s.token(), "/api/bookings",
                bookingJson(s.resourceId(), s.customerId(), at(10, 0), at(11, 0)));

        authGet(s.token(), availabilityUrl(s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").value(2));
    }

    @Test
    void bookingOutsideWorkingHoursIsRejected() throws Exception {
        Setup s = setup("Hours Org");

        authPost(s.token(), "/api/bookings",
                bookingJson(s.resourceId(), s.customerId(), at(13, 0), at(14, 0)))
                .andExpect(status().isBadRequest());
        authPost(s.token(), "/api/bookings",
                bookingJson(s.resourceId(), s.customerId(), at(11, 30), at(12, 30)))
                .andExpect(status().isBadRequest());
        authPost(s.token(), "/api/bookings",
                bookingJson(s.resourceId(), s.customerId(), at(9, 0), at(10, 0)))
                .andExpect(status().isCreated());
    }

    @Test
    void blockedPeriodRemovesAvailabilityAndRejectsBookings() throws Exception {
        Setup s = setup("Blocked Org");

        long periodId = createAndGetId(s.token(), "/api/resources/" + s.resourceId() + "/blocked-periods",
                "{\"startDate\":\"%s\",\"endDate\":\"%s\",\"reason\":\"Maintenance\"}".formatted(date, date));

        authGet(s.token(), availabilityUrl(s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").value(0));
        authPost(s.token(), "/api/bookings",
                bookingJson(s.resourceId(), s.customerId(), at(9, 0), at(10, 0)))
                .andExpect(status().isBadRequest());

        authDelete(s.token(), "/api/resources/" + s.resourceId() + "/blocked-periods/" + periodId)
                .andExpect(status().isNoContent());

        authGet(s.token(), availabilityUrl(s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").value(3));
    }
}