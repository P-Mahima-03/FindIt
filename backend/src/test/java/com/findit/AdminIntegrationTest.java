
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
class AdminIntegrationTest {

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
        item.setDescription("Admin integration test item");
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
            item.setFlagReason("Admin integration test");
            item.setModerationStatus(ModerationStatus.FLAGGED);
        }

        return itemRepository.saveAndFlush(item);
    }

    @Test
    void adminCanRetrieveDashboardStats() throws Exception {
        String token = token("admin@findit.app", "Admin@123");

        mockMvc.perform(get("/api/admin/stats")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").exists())
                .andExpect(jsonPath("$.totalReports").exists())
                .andExpect(jsonPath("$.totalClaims").exists());
    }

    @Test
    void adminCanRetrieveUsersClaimsActivityAndCategories() throws Exception {
        String token = token("admin@findit.app", "Admin@123");

        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/admin/claims")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/admin/activity")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/admin/categories")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void adminCanCreateAndManageUsers() throws Exception {
        String token = token("admin@findit.app", "Admin@123");
        String email = "admin-test-" + UUID.randomUUID() + "@findit.app";

        MvcResult result = mockMvc.perform(post("/api/admin/users")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "fullName", "Admin Test User",
                        "email", email,
                        "password", "Test@123",
                        "phone", "9876543210",
                        "department", "Information Technology",
                        "role", "STUDENT"
                ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();

        Long userId = objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(put("/api/admin/users/" + userId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "fullName", "Updated Admin Test User",
                        "phone", "9999999999",
                        "department", "Computer Science",
                        "role", "STUDENT",
                        "enabled", true
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName")
                        .value("Updated Admin Test User"));

        mockMvc.perform(patch("/api/admin/users/" + userId + "/role")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("role", "STAFF"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STAFF"));

        mockMvc.perform(patch("/api/admin/users/" + userId + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("enabled", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void adminCanCreateUpdateAndToggleCategory() throws Exception {
        String token = token("admin@findit.app", "Admin@123");
        String categoryName = "Admin Category " + UUID.randomUUID();

        MvcResult result = mockMvc.perform(post("/api/admin/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "name", categoryName,
                        "description", "Admin integration test category"
                ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(categoryName))
                .andReturn();

        Long categoryId = objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(put("/api/admin/categories/" + categoryId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "name", categoryName + " Updated",
                        "description", "Updated category description"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value(categoryName + " Updated"));

        mockMvc.perform(patch(
                "/api/admin/categories/" + categoryId + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("active", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void adminCanListFilterUnflagAndDeleteItems() throws Exception {
        String token = token("admin@findit.app", "Admin@123");
        Item item = createItem("Admin flagged item " + UUID.randomUUID(), true);

        mockMvc.perform(get("/api/admin/items")
                .header("Authorization", "Bearer " + token)
                .param("flagged", "true"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/items/" + item.getId() + "/unflag")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(false));

        Item itemToDelete = createItem(
                "Admin delete item " + UUID.randomUUID(), false);

        mockMvc.perform(delete(
                "/api/admin/items/" + itemToDelete.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertFalse(itemRepository.existsById(itemToDelete.getId()));
    }

    @Test
    void adminCannotRemoveOwnPrivilegesOrDisableOwnAccount() throws Exception {
        String token = token("admin@findit.app", "Admin@123");
        User admin = userRepository
                .findByEmailIgnoreCase("admin@findit.app")
                .orElseThrow();

        mockMvc.perform(patch(
                "/api/admin/users/" + admin.getId() + "/role")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("role", "STUDENT"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch(
                "/api/admin/users/" + admin.getId() + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("enabled", false))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCannotAccessAdminEndpoints() throws Exception {
        String token = token("student@example.com", "Student@123");

        mockMvc.perform(get("/api/admin/stats")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/items")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
