package com.example.bookingsystem;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.TimeZone;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
        "app.reminders.enabled=false",
        "app.rate-limit.login-limit=3",
        "app.rate-limit.register-limit=2",
        "app.rate-limit.public-booking-limit=2"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RateLimitTest {

    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JavaMailSender mailSender;

    private ResultActions postFrom(String ip, String url, String json) throws Exception {
        return mockMvc.perform(post(url)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    @Test
    void loginAttemptsAreLimitedPerAddress() throws Exception {
        String wrongLogin = "{\"email\":\"nobody@example.com\",\"password\":\"WrongPassword1\"}";

        for (int i = 0; i < 3; i++) {
            postFrom("10.1.1.1", "/api/auth/login", wrongLogin).andExpect(status().isUnauthorized());
        }
        postFrom("10.1.1.1", "/api/auth/login", wrongLogin)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429));

        // another address is not affected
        postFrom("10.1.1.2", "/api/auth/login", wrongLogin).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationsAreLimitedPerAddress() throws Exception {
        for (int i = 0; i < 2; i++) {
            String json = """
                    {"organizationName":"Limit Org","fullName":"Owner","email":"%s@test.com","password":"Password123"}
                    """.formatted(UUID.randomUUID());
            postFrom("10.2.2.2", "/api/auth/register", json).andExpect(status().isCreated());
        }
        String third = """
                {"organizationName":"Limit Org","fullName":"Owner","email":"%s@test.com","password":"Password123"}
                """.formatted(UUID.randomUUID());
        postFrom("10.2.2.2", "/api/auth/register", third).andExpect(status().isTooManyRequests());
    }

    @Test
    void publicBookingRequestsAreLimitedPerAddress() throws Exception {
        String booking = """
                {"resourceId":1,"customerName":"Guest","customerEmail":"guest@example.com",
                 "startTime":"2030-01-01T10:00:00Z","endTime":"2030-01-01T11:00:00Z"}
                """;
        String url = "/api/public/no-such-business/bookings";

        postFrom("10.3.3.3", url, booking).andExpect(status().isNotFound());
        postFrom("10.3.3.3", url, booking).andExpect(status().isNotFound());
        postFrom("10.3.3.3", url, booking).andExpect(status().isTooManyRequests());
    }
}