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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClaimIntegrationTest {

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

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("token").asText();
    }

    private Item createItem(String title) {
        User reporter = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Item item = new Item();
        item.setTitle(title);
        item.setDescription("Claim integration test item");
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

    private Long submitClaim(Long itemId, String token) throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/items/" + itemId + "/claims")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "proof", "I can identify the unique marks and contents of this item."
                ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    @Test
    void userCanSubmitClaimAndViewMyAndIncomingClaims() throws Exception {
        String claimantToken = token("staff@findit.app", "Staff@123");
        String reporterToken = token("student@example.com", "Student@123");

        Item item = createItem("Claim submit " + UUID.randomUUID());

        submitClaim(item.getId(), claimantToken);

        mockMvc.perform(get("/api/claims/my")
                .header("Authorization", "Bearer " + claimantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/claims/incoming")
                .header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void itemReporterCanApproveClaim() throws Exception {
        String claimantToken = token("staff@findit.app", "Staff@123");
        String reporterToken = token("student@example.com", "Student@123");

        Item item = createItem("Claim approval " + UUID.randomUUID());
        Long claimId = submitClaim(item.getId(), claimantToken);

        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                .header("Authorization", "Bearer " + reporterToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "status", "APPROVED",
                        "reviewNote", "Ownership proof verified successfully."
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        assertEquals(ItemStatus.CLAIMED,
                itemRepository.findById(item.getId()).orElseThrow().getStatus());
    }

    @Test
    void itemReporterCanRejectClaim() throws Exception {
        String claimantToken = token("staff@findit.app", "Staff@123");
        String reporterToken = token("student@example.com", "Student@123");

        Item item = createItem("Claim rejection " + UUID.randomUUID());
        Long claimId = submitClaim(item.getId(), claimantToken);

        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                .header("Authorization", "Bearer " + reporterToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "status", "REJECTED",
                        "reviewNote", "The submitted ownership proof is insufficient."
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        assertEquals(ItemStatus.OPEN,
                itemRepository.findById(item.getId()).orElseThrow().getStatus());
    }

    @Test
    void claimantCanDisputePendingClaim() throws Exception {
        String claimantToken = token("staff@findit.app", "Staff@123");

        Item item = createItem("Claim dispute " + UUID.randomUUID());
        Long claimId = submitClaim(item.getId(), claimantToken);

        mockMvc.perform(post("/api/claims/" + claimId + "/dispute")
                .header("Authorization", "Bearer " + claimantToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "reason", "I have additional proof of ownership."
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disputed").value(true))
                .andExpect(jsonPath("$.status").value("DISPUTED"));
    }

    @Test
    void unauthorizedStudentCannotViewClaimsForAnotherUsersItem() throws Exception {
        String outsiderToken = token("desk@example.com", "Campus@123");

        Item item = createItem("Claim access " + UUID.randomUUID());

        mockMvc.perform(get("/api/items/" + item.getId() + "/claims")
                .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCanViewAllClaimsButStudentCannot() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");
        String studentToken = token("student@example.com", "Student@123");

        mockMvc.perform(get("/api/claims")
                .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/claims")
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotClaimOwnItemOrSubmitInvalidProof() throws Exception {
        String studentToken = token("student@example.com", "Student@123");

        Item item = createItem("Own claim " + UUID.randomUUID());

        mockMvc.perform(post("/api/items/" + item.getId() + "/claims")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "proof", "This is my own item and I reported it."
                ))))
                .andExpect(status().isBadRequest());

        Item anotherItem = createItem("Invalid proof " + UUID.randomUUID());

        mockMvc.perform(post("/api/items/" + anotherItem.getId() + "/claims")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "proof", "short"
                ))))
                .andExpect(status().isBadRequest());
    }
}
