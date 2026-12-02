package com.example.bookingsystem;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

class PublicBookingTest extends AbstractIntegrationTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yangon");

    private final LocalDate date = LocalDate.now(ZONE).plusDays(10);

    private record Business(String ownerToken, String slug, long resourceId) {
    }

    /** A business in Yangon time with a resource open 09:00-12:00 every day. */
    private Business openBusiness(String name) throws Exception {
        String token = registerAndLogin(name);
        authPutJson(token, "/api/organization/time-zone", "{\"timeZone\":\"Asia/Yangon\"}")
                .andExpect(status().isOk());
        long resourceId = createResource(token, "Public Room");
        authPutJson(token, "/api/resources/" + resourceId + "/working-hours", allWeek("09:00", "12:00"))
                .andExpect(status().isOk());
        MvcResult organization = authGet(token, "/api/organization")
                .andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(organization.getResponse().getContentAsString(), "$.slug");
        return new Business(token, slug, resourceId);
    }

    private Instant at(int hour, int minute) {
        return date.atTime(LocalTime.of(hour, minute)).atZone(ZONE).toInstant();
    }

    private String availabilityUrl(Business business) {
        return "/api/public/" + business.slug() + "/resources/" + business.resourceId()
                + "/availability?date=" + date + "&durationMinutes=60&stepMinutes=60";
    }

    private String publicBookingJson(long resourceId, String email, Instant start, Instant end) {
        return """
                {"resourceId":%d,"customerName":"Guest User","customerEmail":"%s",
                 "customerPhone":"0911111111","startTime":"%s","endTime":"%s"}
                """.formatted(resourceId, email, start, end);
    }

    private ResultActions publicPost(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void publicPagesWorkWithoutLogin() throws Exception {
        Business business = openBusiness("Public Pages Org");

        mockMvc.perform(get("/api/public/" + business.slug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("Asia/Yangon"));
        mockMvc.perform(get("/api/public/" + business.slug() + "/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Public Room"));
        mockMvc.perform(get(availabilityUrl(business)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").value(3));
    }

    @Test
    void guestCanBookViewAndCancel() throws Exception {
        Business business = openBusiness("Guest Org");
        String base = "/api/public/" + business.slug();

        MvcResult created = publicPost(base + "/bookings",
                publicBookingJson(business.resourceId(), uniqueEmail(), at(10, 0), at(11, 0)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String reference = JsonPath.read(created.getResponse().getContentAsString(), "$.reference");

        mockMvc.perform(get(availabilityUrl(business)))
                .andExpect(jsonPath("$.slots.length()").value(2));
        mockMvc.perform(get(base + "/bookings/" + reference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceName").value("Public Room"));
        authGet(business.ownerToken(), "/api/bookings")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(post(base + "/bookings/" + reference + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(get(availabilityUrl(business)))
                .andExpect(jsonPath("$.slots.length()").value(3));
    }

    @Test
    void overlappingPublicBookingIsRejected() throws Exception {
        Business business = openBusiness("Public Overlap Org");
        String url = "/api/public/" + business.slug() + "/bookings";

        publicPost(url, publicBookingJson(business.resourceId(), uniqueEmail(), at(10, 0), at(11, 0)))
                .andExpect(status().isCreated());
        publicPost(url, publicBookingJson(business.resourceId(), uniqueEmail(), at(10, 30), at(11, 30)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPublicRequestsAreRejected() throws Exception {
        Business business = openBusiness("Public Invalid Org");
        String url = "/api/public/" + business.slug() + "/bookings";

        mockMvc.perform(get("/api/public/no-such-business"))
                .andExpect(status().isNotFound());
        publicPost(url, publicBookingJson(business.resourceId(), "not-an-email", at(10, 0), at(11, 0)))
                .andExpect(status().isBadRequest());
        publicPost(url, publicBookingJson(business.resourceId(), uniqueEmail(), at(13, 0), at(14, 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resourceOfAnotherBusinessIsNotReachable() throws Exception {
        Business first = openBusiness("Public First Org");
        Business second = openBusiness("Public Second Org");

        publicPost("/api/public/" + second.slug() + "/bookings",
                publicBookingJson(first.resourceId(), uniqueEmail(), at(10, 0), at(11, 0)))
                .andExpect(status().isNotFound());
    }
}