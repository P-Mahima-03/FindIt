package com.findit;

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
class HandoverIntegrationTest {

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

        return objectMapper.readTree(result.getResponse()
                .getContentAsString()).get("token").asText();
    }

    private Item createItem(String title) {
        User reporter = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Item item = new Item();
        item.setTitle(title);
        item.setDescription("Handover integration test item");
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

    private Map<String, String> handoverRequest() {
        return Map.of(
                "recipientName", "Test Recipient",
                "recipientEmail", "recipient@example.com",
                "studentIdNumber", "STU-" + UUID.randomUUID(),
                "handoverNote", "Identity verified during handover."
        );
    }

    private Long submitAndApproveClaim(Item item, String staffToken,
                                       String reporterToken) throws Exception {
        MvcResult claimResult = mockMvc.perform(
                post("/api/items/" + item.getId() + "/claims")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "proof", "I can identify the unique marks and contents of this item."
                ))))
                .andExpect(status().isCreated())
                .andReturn();

        Long claimId = objectMapper.readTree(
                claimResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(patch("/api/claims/" + claimId + "/review")
                .header("Authorization", "Bearer " + reporterToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "status", "APPROVED",
                        "reviewNote", "Ownership proof verified successfully."
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        return claimId;
    }

    @Test
    void staffCanDirectlyHandOverItem() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");
        Item item = createItem("Direct handover " + UUID.randomUUID());

        mockMvc.perform(patch("/api/staff/items/" + item.getId() + "/handover")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDED_OVER"));

        assertEquals(ItemStatus.HANDED_OVER,
                itemRepository.findById(item.getId()).orElseThrow().getStatus());
    }

    @Test
    void staffCannotHandOverRestrictedItem() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");
        Item item = createItem("Restricted handover " + UUID.randomUUID());
        item.setStatus(ItemStatus.RESTRICTED);
        itemRepository.saveAndFlush(item);

        mockMvc.perform(patch("/api/staff/items/" + item.getId() + "/handover")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isConflict());
    }

    @Test
    void staffCannotHandOverSameItemTwice() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");
        Item item = createItem("Duplicate handover " + UUID.randomUUID());

        mockMvc.perform(patch("/api/staff/items/" + item.getId() + "/handover")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/staff/items/" + item.getId() + "/handover")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isConflict());
    }

    @Test
    void staffCanHandOverApprovedClaim() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");
        String reporterToken = token("student@example.com", "Student@123");
        Item item = createItem("Approved claim handover " + UUID.randomUUID());
        Long claimId = submitAndApproveClaim(item, staffToken, reporterToken);

        mockMvc.perform(post("/api/staff/claims/" + claimId + "/handover")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDED_OVER"));

        assertEquals(ItemStatus.HANDED_OVER,
                itemRepository.findById(item.getId()).orElseThrow().getStatus());
    }

    @Test
    void staffCannotHandOverPendingClaim() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");
        Item item = createItem("Pending claim handover " + UUID.randomUUID());

        MvcResult result = mockMvc.perform(
                post("/api/items/" + item.getId() + "/claims")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "proof", "I can identify the unique marks and contents of this item."
                ))))
                .andExpect(status().isCreated())
                .andReturn();

        Long claimId = objectMapper.readTree(
                result.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/staff/claims/" + claimId + "/handover")
                .header("Authorization", "Bearer " + staffToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCannotAccessStaffHandoverEndpoints() throws Exception {
        String studentToken = token("student@example.com", "Student@123");
        Item item = createItem("Access control " + UUID.randomUUID());

        mockMvc.perform(patch("/api/staff/items/" + item.getId() + "/handover")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(handoverRequest())))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/staff/handovers")
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCanRetrieveHandoverList() throws Exception {
        String staffToken = token("staff@findit.app", "Staff@123");

        mockMvc.perform(get("/api/staff/handovers")
                .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
