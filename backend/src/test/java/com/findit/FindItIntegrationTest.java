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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FindItIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("email", email, "password", password)
        );
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void registerLoginAndProtectedEndpointsWork() throws Exception {
        // Unauthenticated dashboard should be rejected
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isUnauthorized());

        // Register a fresh user
        String registerBody = objectMapper.writeValueAsString(java.util.Map.of(
                "fullName", "Test User",
                "email", "testuser@findit.test",
                "password", "Secure@123",
                "phone", "555-1234",
                "department", "Engineering"
        ));

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("testuser@findit.test"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();

        String token = objectMapper.readTree(regResult.getResponse().getContentAsString()).get("token").asText();

        // Duplicate registration must fail with 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isConflict());

        // Member cannot access admin endpoint
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // Member can access dashboard stats
        mockMvc.perform(get("/api/dashboard/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReports", greaterThan(0)));
    }

    @Test
    void itemLifecycleAndClaimWorkflow() throws Exception {
        String finderToken = loginAndGetToken("desk@example.com", "Campus@123");
        String claimantToken = loginAndGetToken("student@example.com", "Student@123");
        String adminToken = loginAndGetToken("admin@findit.app", "Admin@123");

        // Finder creates a FOUND item
        String itemBody = objectMapper.writeValueAsString(java.util.Map.of(
                "title", "Test Fountain Pen",
                "description", "Deep forest green fountain pen found in lecture hall A.",
                "type", "FOUND",
                "category", "Accessories",
                "location", "Lecture Hall A",
                "eventDate", LocalDate.now().toString()
        ));

        MvcResult created = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + finderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();

        long itemId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Owner cannot claim own item
        String claimBody = objectMapper.writeValueAsString(java.util.Map.of(
                "proof", "It has my initials engraved cleanly on the pocket clip."
        ));
        mockMvc.perform(post("/api/items/" + itemId + "/claims")
                        .header("Authorization", "Bearer " + finderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isBadRequest());

        // Claimant submits claim
        MvcResult claimRes = mockMvc.perform(post("/api/items/" + itemId + "/claims")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long claimId = objectMapper.readTree(claimRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate claim prevented
        mockMvc.perform(post("/api/items/" + itemId + "/claims")
                        .header("Authorization", "Bearer " + claimantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isConflict());

        // Unauthorized third user cannot approve
        String thirdToken = loginAndGetToken("maya@findit.app", "Maya@123");
        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + thirdToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());

        // Finder approves claim -> item becomes CLAIMED
        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + finderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"reviewNote\":\"Verified!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/items/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLAIMED"));

        // Admin can access admin stats
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers", greaterThanOrEqualTo(4)));

        // Admin cleans up test item
        mockMvc.perform(delete("/api/admin/items/" + itemId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }
}
