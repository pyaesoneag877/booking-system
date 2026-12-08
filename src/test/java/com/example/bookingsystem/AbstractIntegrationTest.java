package com.example.bookingsystem;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;
import java.util.UUID;

import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest(properties = {"app.reminders.enabled=false", "app.rate-limit.enabled=false"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {

    // The tests do not run main(), so set UTC here (avoids the Asia/Rangoon problem)
    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    protected static final String PASSWORD = "Password123";

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected JavaMailSender mailSender;

    protected String uniqueEmail() {
        return UUID.randomUUID() + "@test.com";
    }

    protected void register(String organizationName, String email) throws Exception {
        String body = """
                {"organizationName":"%s","fullName":"Test Owner","email":"%s","password":"%s"}
                """.formatted(organizationName, email, PASSWORD);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    protected ResultActions tryLogin(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    protected String login(String email, String password) throws Exception {
        MvcResult result = tryLogin(email, password).andExpect(status().isOk()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    /** Registers a new business with an OWNER and returns the owner's token. */
    protected String registerAndLogin(String organizationName) throws Exception {
        String email = uniqueEmail();
        register(organizationName, email);
        return login(email, PASSWORD);
    }

    protected ResultActions authGet(String token, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    protected ResultActions authPost(String token, String url, String json) throws Exception {
        return mockMvc.perform(post(url)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    protected ResultActions authPut(String token, String url) throws Exception {
        return mockMvc.perform(put(url).header("Authorization", "Bearer " + token));
    }

    /** POSTs and expects 201, then returns the id from the response. */
    protected long createAndGetId(String token, String url, String json) throws Exception {
        MvcResult result = authPost(token, url, json).andExpect(status().isCreated()).andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    protected long createResource(String token, String name) throws Exception {
        String json = """
                {"name":"%s","type":"MEETING_ROOM","capacity":10}
                """.formatted(name);
        return createAndGetId(token, "/api/resources", json);
    }

    protected long createCustomer(String token) throws Exception {
        String json = """
                {"fullName":"Test Customer","email":"%s"}
                """.formatted(uniqueEmail());
        return createAndGetId(token, "/api/customers", json);
    }

    protected String bookingJson(long resourceId, long customerId, Instant start, Instant end) {
        return """
                {"resourceId":%d,"customerId":%d,"startTime":"%s","endTime":"%s"}
                """.formatted(resourceId, customerId, start, end);
    }

    protected String allWeek(String open, String close) {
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

    protected ResultActions authPutJson(String token, String url, String json) throws Exception {
        return mockMvc.perform(put(url)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    protected ResultActions authDelete(String token, String url) throws Exception {
        return mockMvc.perform(delete(url).header("Authorization", "Bearer " + token));
    }

    /** All emails the mock mail sender received for one address. */
    protected List<SimpleMailMessage> mailsTo(String email) {
        return Mockito.mockingDetails(mailSender).getInvocations().stream()
                .filter(invocation -> invocation.getMethod().getName().equals("send"))
                .map(invocation -> invocation.getArguments()[0])
                .filter(SimpleMailMessage.class::isInstance)
                .map(SimpleMailMessage.class::cast)
                .filter(message -> message.getTo() != null && Arrays.asList(message.getTo()).contains(email))
                .toList();
    }
}