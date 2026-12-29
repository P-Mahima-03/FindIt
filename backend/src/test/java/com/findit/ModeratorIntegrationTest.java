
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
class ModeratorIntegrationTest {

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

    private Item createItem(String title, boolean flagged) {
        User reporter = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Item item = new Item();
        item.setTitle(title);
        item.setDescription("Moderator integration test item");
        item.setType(ItemType.FOUND);
        item.setCategory("Electronics");
        item.setLocation("College Library");
        item.setEventDate(LocalDate.now());
        item.setReporterName(reporter.getFullName());
        item.setReporterEmail(reporter.getEmail());
        item.setReporter(reporter);
        item.setStatus(ItemStatus.OPEN);
        item.setFlagged(flagged);

        if (flagged) {
            item.setFlagReason("Moderator integration test");
            item.setModerationStatus(ModerationStatus.FLAGGED);
        }

        return itemRepository.saveAndFlush(item);
    }

    @Test
    void moderatorCanRetrieveDashboardStats() throws Exception {
        String token = token("moderator@findit.app", "Mod@123");

        mockMvc.perform(get("/api/moderator/stats")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flaggedItems").exists())
                .andExpect(jsonPath("$.restrictedItems").exists())
                .andExpect(jsonPath("$.disputedClaims").exists());
    }

    @Test
    void moderatorCanRetrieveFlaggedItems() throws Exception {
        String token = token("moderator@findit.app", "Mod@123");
        Item item = createItem("Flagged moderator test item", true);

        mockMvc.perform(get("/api/moderator/items")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.id == " + item.getId() + ")]")
                        .exists());
    }

    @Test
    void moderatorCanRetrieveDuplicatesAndDisputedClaims() throws Exception {
        String token = token("moderator@findit.app", "Mod@123");

        mockMvc.perform(get("/api/moderator/duplicates")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/moderator/claims/disputed")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void moderatorCanApproveFlaggedItem() throws Exception {
        String token = token("moderator@findit.app", "Mod@123");
        Item item = createItem("Approve moderator test item", true);

        mockMvc.perform(patch("/api/moderator/items/" + item.getId() + "/review")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "decision", "APPROVE",
                        "reason", "Item details successfully verified"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        Item updated = itemRepository.findById(item.getId()).orElseThrow();
        assertFalse(updated.isFlagged());
        assertEquals(ModerationStatus.APPROVED, updated.getModerationStatus());
    }

    @Test
    void moderatorCanRetrieveUsersAndActivity() throws Exception {
        String token = token("moderator@findit.app", "Mod@123");

        mockMvc.perform(get("/api/moderator/users")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/moderator/activity")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void studentCannotAccessModeratorEndpoints() throws Exception {
        String token = token("student@example.com", "Student@123");

        mockMvc.perform(get("/api/moderator/stats")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/moderator/items")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
