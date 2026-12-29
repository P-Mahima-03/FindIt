package com.findit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoleBasedAccessIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void rbacBlocksUnauthorizedCrossRoleApiAccess() throws Exception {
        String studentToken = login("student@example.com", "Student@123");
        String staffToken = login("staff@findit.app", "Staff@123");
        String modToken = login("moderator@findit.app", "Mod@123");
        String adminToken = login("admin@findit.app", "Admin@123");

        // Student blocked from staff, moderator, and admin APIs
        mockMvc.perform(get("/api/staff/stats").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/moderator/stats").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Staff allowed on staff APIs, blocked on moderator & admin
        mockMvc.perform(get("/api/staff/stats").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/moderator/stats").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        // Moderator allowed on moderator APIs, blocked on staff & admin
        mockMvc.perform(get("/api/moderator/stats").header("Authorization", "Bearer " + modToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/staff/stats").header("Authorization", "Bearer " + modToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + modToken))
                .andExpect(status().isForbidden());

        // Admin allowed everywhere
        mockMvc.perform(get("/api/staff/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/moderator/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentUsers", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.staffUsers", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.moderatorUsers", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.adminUsers", greaterThanOrEqualTo(1)));
    }

    @Test
    void fullItemLifecycleAcrossAllFourRoles() throws Exception {
        String studentToken = login("student@example.com", "Student@123");
        String claimantToken = login("maya@findit.app", "Maya@123");
        String staffToken = login("staff@findit.app", "Staff@123");
        String modToken = login("moderator@findit.app", "Mod@123");
        String adminToken = login("admin@findit.app", "Admin@123");

        // 1. Student reports a FOUND item
        String itemJson = objectMapper.writeValueAsString(Map.of(
                "title", "RBAC Test Leather Watch",
                "description", "Analog wristwatch with brown leather strap found near library stairs.",
                "type", "FOUND",
                "category", "Accessories",
                "location", "Library Stairs",
                "eventDate", LocalDate.now().toString()
        ));
        MvcResult itemRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long itemId = objectMapper.readTree(itemRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Staff verifies the found item
        mockMvc.perform(patch("/api/staff/items/" + itemId + "/verify")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("staffNotes", "Stored in Vault A3"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.staffVerified").value(true))
                .andExpect(jsonPath("$.status").value("VERIFIED"));

        // 3. Another student flags the item & moderator approves it
        mockMvc.perform(post("/api/items/" + itemId + "/flag")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Checking serial authenticity"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(true));

        mockMvc.perform(patch("/api/moderator/items/" + itemId + "/review")
                        .header("Authorization", "Bearer " + modToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "decision", "APPROVE",
                                "reason", "Verified legitimate campus report"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(false))
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        // 4. Claimant submits ownership claim
        MvcResult claimRes = mockMvc.perform(post("/api/items/" + itemId + "/claims")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("proof", "Backplate engraved with ML-2026."))))
                .andExpect(status().isCreated())
                .andReturn();
        long claimId = objectMapper.readTree(claimRes.getResponse().getContentAsString()).get("id").asLong();

        // 5. Staff approves claim -> READY_FOR_HANDOVER
        mockMvc.perform(patch("/api/staff/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "APPROVED",
                                "reviewNote", "Proof verified against vault item."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 6. Staff completes student-ID verified handover -> HANDED_OVER
        mockMvc.perform(post("/api/staff/claims/" + claimId + "/handover")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recipientName", "Maya Lin",
                                "recipientEmail", "maya@findit.app",
                                "studentIdNumber", "STU-99887",
                                "handoverNote", "ID checked and signed."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDED_OVER"))
                .andExpect(jsonPath("$.handoverVerified").value(true));

        mockMvc.perform(get("/api/items/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDED_OVER"));

        // 7. Admin cleans up
        mockMvc.perform(delete("/api/admin/items/" + itemId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminUserAndCategoryManagementWork() throws Exception {
        String adminToken = login("admin@findit.app", "Admin@123");

        // Admin creates a new STAFF account
        MvcResult createdUser = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "New Helpdesk Staff",
                                "email", "newstaff@findit.test",
                                "password", "Staff@1234",
                                "department", "Library Desk",
                                "role", "STAFF"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STAFF"))
                .andReturn();
        long userId = objectMapper.readTree(createdUser.getResponse().getContentAsString()).get("id").asLong();

        // Admin updates role to MODERATOR
        mockMvc.perform(patch("/api/admin/users/" + userId + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "MODERATOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MODERATOR"));

        // Admin deactivates account
        mockMvc.perform(patch("/api/admin/users/" + userId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("enabled", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // Admin creates a category
        MvcResult catRes = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Lab Equipment",
                                "description", "Goggles, coats, and kits"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Lab Equipment"))
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        // Admin toggles category
        mockMvc.perform(patch("/api/admin/categories/" + catId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("active", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Notifications endpoint works
        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
