
package com.findit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.findit.model.*;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StaffIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired ItemRepository itemRepository;

    private String token(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(
                result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private Item createItem(String title) {
        User reporter = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Item item = new Item();
        item.setTitle(title);
        item.setDescription("Staff integration test item");
        item.setType(ItemType.FOUND);
        item.setCategory("Electronics");
        item.setLocation("College Library");
        item.setEventDate(LocalDate.now());
        item.setReporterName(reporter.getFullName());
        item.setReporterEmail(reporter.getEmail());
        item.setReporter(reporter);
        item.setStatus(ItemStatus.OPEN);

        return itemRepository.saveAndFlush(item);
    }

    @Test
    void staffCanRetrieveDashboardStats() throws Exception {
        String token = token("staff@findit.app", "Staff@123");

        mockMvc.perform(get("/api/staff/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingVerification").exists())
                .andExpect(jsonPath("$.verifiedItems").exists())
                .andExpect(jsonPath("$.pendingClaims").exists());
    }

    @Test
    void staffCanRetrieveItems() throws Exception {
        String token = token("staff@findit.app", "Staff@123");
        Item item = createItem("Staff list integration test");

        mockMvc.perform(get("/api/staff/items")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.id == " + item.getId() + ")]")
                        .exists());
    }

    @Test
    void staffCanFilterPendingVerificationItems() throws Exception {
        String token = token("staff@findit.app", "Staff@123");
        Item item = createItem("Pending verification test");

        mockMvc.perform(get("/api/staff/items")
                        .param("filter", "pending_verification")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + item.getId() + ")]")
                        .exists());
    }

    @Test
    void staffCanVerifyItem() throws Exception {
        String token = token("staff@findit.app", "Staff@123");
        Item item = createItem("Staff verification test");

        mockMvc.perform(patch("/api/staff/items/{id}/verify", item.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("staffNotes", "Verified by integration test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.staffVerified").value(true));

        Item saved = itemRepository.findById(item.getId()).orElseThrow();
        assertTrue(saved.isStaffVerified());
        assertEquals(ItemStatus.VERIFIED, saved.getStatus());
    }

    @Test
    void staffCanUpdateItemStatus() throws Exception {
        String token = token("staff@findit.app", "Staff@123");
        Item item = createItem("Staff status update test");

        mockMvc.perform(patch("/api/staff/items/{id}/status", item.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("status", "VERIFIED",
                                        "staffNotes", "Status updated by staff"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"));

        assertEquals(ItemStatus.VERIFIED,
                itemRepository.findById(item.getId()).orElseThrow().getStatus());
    }

    @Test
    void staffCanRetrieveClaimsHandoversAndActivity() throws Exception {
        String token = token("staff@findit.app", "Staff@123");

        mockMvc.perform(get("/api/staff/claims")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/staff/handovers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/staff/activity")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void studentCannotAccessStaffEndpoints() throws Exception {
        String token = token("student@example.com", "Student@123");

        mockMvc.perform(get("/api/staff/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/staff/items")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}

