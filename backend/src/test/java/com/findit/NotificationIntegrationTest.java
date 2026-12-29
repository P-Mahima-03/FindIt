
package com.findit;

import com.findit.model.Notification;
import com.findit.model.User;
import com.findit.repo.NotificationRepository;
import com.findit.repo.UserRepository;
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

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    private String loginAndGetToken(String email, String password)
            throws Exception {
        String body = objectMapper.writeValueAsString(
                Map.of("email", email, "password", password)
        );

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return json.get("token").asText();
    }

    private Notification createNotification(
            User user, String title) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage("Integration test notification.");
        notification.setType("INFO");
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now().plusMinutes(2));

        return notificationRepository.saveAndFlush(notification);
    }

    @Test
    void authenticatedUserCanRetrieveNotifications() throws Exception {
        String token = loginAndGetToken(
                "student@example.com", "Student@123");

        User student = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Notification notification = createNotification(
                student, "Notification list test");

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id")
                        .value(notification.getId()))
                .andExpect(jsonPath("$[0].title")
                        .value("Notification list test"))
                .andExpect(jsonPath("$[0].read").value(false));
    }

    @Test
    void unreadCountReturnsCorrectCount() throws Exception {
        String token = loginAndGetToken(
                "student@example.com", "Student@123");

        User student = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        long initialCount = notificationRepository
                .countByUserIdAndReadFalse(student.getId());

        createNotification(student, "Unread count test");

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count")
                        .value(initialCount + 1));
    }

    @Test
    void userCanMarkOwnNotificationAsRead() throws Exception {
        String token = loginAndGetToken(
                "student@example.com", "Student@123");

        User student = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Notification notification = createNotification(
                student, "Mark as read test");

        mockMvc.perform(patch(
                        "/api/notifications/{id}/read",
                        notification.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(notification.getId()))
                .andExpect(jsonPath("$.read").value(true));

        assertTrue(notificationRepository
                .findById(notification.getId())
                .orElseThrow().isRead());
    }

    @Test
    void userCannotModifyAnotherUsersNotification() throws Exception {
        String token = loginAndGetToken(
                "student@example.com", "Student@123");

        User desk = userRepository
                .findByEmailIgnoreCase("desk@example.com")
                .orElseThrow();

        Notification notification = createNotification(
                desk, "Other user notification");

        mockMvc.perform(patch(
                        "/api/notifications/{id}/read",
                        notification.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        assertFalse(notificationRepository
                .findById(notification.getId())
                .orElseThrow().isRead());
    }

    @Test
    void markAllNotificationsAsReadWorks() throws Exception {
        String token = loginAndGetToken(
                "student@example.com", "Student@123");

        User student = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Notification first = createNotification(
                student, "First mark all test");

        Notification second = createNotification(
                student, "Second mark all test");

        mockMvc.perform(post("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertTrue(notificationRepository
                .findById(first.getId()).orElseThrow().isRead());

        assertTrue(notificationRepository
                .findById(second.getId()).orElseThrow().isRead());
    }

    @Test
    void unauthenticatedUserCannotAccessNotifications()
            throws Exception {

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/notifications/unread-count"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/notifications/read-all"))
                .andExpect(status().isUnauthorized());
    }
}
