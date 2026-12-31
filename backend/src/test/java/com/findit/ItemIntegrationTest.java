package com.findit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.findit.model.*;
import com.findit.repo.ClaimRepository;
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
class ItemIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired ItemRepository itemRepository;
    @Autowired ClaimRepository claimRepository;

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
        item.setDescription("Item integration test description");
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

    private Map<String, Object> itemRequest(String title) {
        return Map.of(
                "title", title,
                "description", "Integration test item description",
                "type", "FOUND",
                "category", "Electronics",
                "location", "College Library",
                "eventDate", LocalDate.now().toString()
        );
    }

    @Test
    void studentCanCreateItem() throws Exception {
        String token = token("student@example.com", "Student@123");

        mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                itemRequest("Created item integration test"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Created item integration test"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void usersCanListAndSearchItems() throws Exception {
        String token = token("student@example.com", "Student@123");
        Item item = createItem("Unique search integration item");

        mockMvc.perform(get("/api/items")
                        .param("q", "Unique search integration item")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[?(@.id == " + item.getId() + ")]")
                        .exists());
    }

    @Test
    void studentCanViewOwnItems() throws Exception {
        String token = token("student@example.com", "Student@123");
        Item item = createItem("My items integration test");

        mockMvc.perform(get("/api/items/my")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[?(@.id == " + item.getId() + ")]")
                        .exists());
    }

    @Test
    void ownerCanUpdateItem() throws Exception {
        String token = token("student@example.com", "Student@123");
        Item item = createItem("Original item title");

        mockMvc.perform(put("/api/items/{id}", item.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                itemRequest("Updated item integration test"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Updated item integration test"));
    }

    @Test
    void ownerCanDeleteItem() throws Exception {
        String token = token("student@example.com", "Student@123");
        Item item = createItem("Delete item integration test");

        mockMvc.perform(delete("/api/items/{id}", item.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertFalse(itemRepository.existsById(item.getId()));
    }

    @Test
    void anotherStudentCannotUpdateOrDeleteItem() throws Exception {
        String token = token("desk@example.com", "Campus@123");
        Item item = createItem("Ownership permission integration test");

        mockMvc.perform(put("/api/items/{id}", item.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                itemRequest("Unauthorized update attempt"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/items/{id}", item.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanFlagAnotherUsersItemButCannotFlagOwnItem() throws Exception {
        String token = token("desk@example.com", "Campus@123");
        Item item = createItem("Flag item integration test");

        mockMvc.perform(post("/api/items/{id}/flag", item.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("reason", "Suspicious listing details"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(true));

        Item ownItem = createItem("Own item flag integration test");
        String ownerToken = token("student@example.com", "Student@123");

        mockMvc.perform(post("/api/items/{id}/flag", ownItem.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("reason", "Trying to flag own item"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listingAndDetailIncludeTotalClaimCountAcrossAllStatuses() throws Exception {
        String ownerToken = token("student@example.com", "Student@123");
        User claimant = userRepository.findByEmailIgnoreCase("desk@example.com").orElseThrow();
        Item withClaims = createItem("Claim count batch target all statuses");
        Item withoutClaims = createItem("Claim count batch target zero claims");

        for (ClaimStatus status : ClaimStatus.values()) {
            Claim claim = new Claim();
            claim.setItem(withClaims);
            claim.setClaimant(claimant);
            claim.setClaimantName(claimant.getFullName());
            claim.setClaimantEmail(claimant.getEmail());
            claim.setProof("Proof for status " + status.name());
            claim.setStatus(status);
            claimRepository.saveAndFlush(claim);
        }

        assertEquals(ClaimStatus.values().length, claimRepository.countByItemId(withClaims.getId()));
        assertEquals(0L, claimRepository.countByItemId(withoutClaims.getId()));

        mockMvc.perform(get("/api/items")
                        .param("q", "Claim count batch target")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + withClaims.getId() + ")].claimCount")
                        .value(org.hamcrest.Matchers.contains(5)))
                .andExpect(jsonPath("$.content[?(@.id == " + withClaims.getId() + ")].pendingClaimCount")
                        .value(org.hamcrest.Matchers.contains(1)))
                .andExpect(jsonPath("$.content[?(@.id == " + withoutClaims.getId() + ")].claimCount")
                        .value(org.hamcrest.Matchers.contains(0)))
                .andExpect(jsonPath("$.content[?(@.id == " + withoutClaims.getId() + ")].pendingClaimCount")
                        .value(org.hamcrest.Matchers.contains(0)));

        mockMvc.perform(get("/api/items/{id}", withClaims.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimCount").value(5))
                .andExpect(jsonPath("$.pendingClaimCount").value(1));

        mockMvc.perform(get("/api/items/my")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + withClaims.getId() + ")].claimCount")
                        .value(org.hamcrest.Matchers.contains(5)))
                .andExpect(jsonPath("$[?(@.id == " + withClaims.getId() + ")].pendingClaimCount")
                        .value(org.hamcrest.Matchers.contains(1)))
                .andExpect(jsonPath("$[?(@.id == " + withoutClaims.getId() + ")].claimCount")
                        .value(org.hamcrest.Matchers.contains(0)));
    }
}
