package com.example.bookingsystem;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class TenantAndRoleTest extends AbstractIntegrationTest {

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        String email = uniqueEmail();
        register("Login Org", email);

        tryLogin(email, "WrongPassword1").andExpect(status().isUnauthorized());
    }

    @Test
    void businessesCannotSeeEachOthersData() throws Exception {
        String ownerA = registerAndLogin("Business A");
        String ownerB = registerAndLogin("Business B");

        long resourceOfA = createResource(ownerA, "Room of A");

        authGet(ownerB, "/api/resources")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        authGet(ownerB, "/api/resources/" + resourceOfA)
                .andExpect(status().isNotFound());
    }

    @Test
    void staffCanReadButCannotCreateResources() throws Exception {
        String owner = registerAndLogin("Staff Org");
        String staffEmail = uniqueEmail();
        authPost(owner, "/api/staff", """
                {"fullName":"Staff One","email":"%s","password":"%s"}
                """.formatted(staffEmail, PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STAFF"));

        String staff = login(staffEmail, PASSWORD);

        authGet(staff, "/api/resources").andExpect(status().isOk());
        authPost(staff, "/api/resources", """
                {"name":"Not allowed","type":"MEETING_ROOM"}
                """).andExpect(status().isForbidden());
        authGet(staff, "/api/staff").andExpect(status().isForbidden());
    }

    @Test
    void disabledStaffCannotLogIn() throws Exception {
        String owner = registerAndLogin("Disable Org");
        String staffEmail = uniqueEmail();
        long staffId = createAndGetId(owner, "/api/staff", """
                {"fullName":"Staff Two","email":"%s","password":"%s"}
                """.formatted(staffEmail, PASSWORD));

        authPut(owner, "/api/staff/" + staffId + "/disable").andExpect(status().isOk());
        tryLogin(staffEmail, PASSWORD).andExpect(status().isUnauthorized());

        authPut(owner, "/api/staff/" + staffId + "/enable").andExpect(status().isOk());
        tryLogin(staffEmail, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void changingPasswordReplacesTheOldOne() throws Exception {
        String email = uniqueEmail();
        register("Password Org", email);
        String token = login(email, PASSWORD);

        authPost(token, "/api/auth/change-password", """
                {"currentPassword":"WrongOldPass1","newPassword":"NewPassword456"}
                """).andExpect(status().isBadRequest());

        authPost(token, "/api/auth/change-password", """
                {"currentPassword":"%s","newPassword":"NewPassword456"}
                """.formatted(PASSWORD)).andExpect(status().isNoContent());

        tryLogin(email, PASSWORD).andExpect(status().isUnauthorized());
        tryLogin(email, "NewPassword456").andExpect(status().isOk());
    }
}