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
import org.springframework.mock.web.MockMultipartFile;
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
class FileIntegrationTest {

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

    private Item createItem() {
        User reporter = userRepository
                .findByEmailIgnoreCase("student@example.com")
                .orElseThrow();

        Item item = new Item();
        item.setTitle("File test " + UUID.randomUUID());
        item.setDescription("File integration test item");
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

    private MockMultipartFile validImage() {
        return new MockMultipartFile(
                "file", "sample.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A}
        );
    }

    @Test
    void ownerCanUploadAndRetrieveImage() throws Exception {
        String studentToken = token("student@example.com", "Student@123");
        Item item = createItem();

        MvcResult upload = mockMvc.perform(
                multipart("/api/items/" + item.getId() + "/image")
                .file(validImage())
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").isNotEmpty())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                upload.getResponse().getContentAsString());
        String imageUrl = response.get("imageUrl").asText();
        String filename = imageUrl.substring(imageUrl.lastIndexOf('/') + 1);

        mockMvc.perform(get("/api/files/" + filename))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(header().exists("Cache-Control"));
    }

    @Test
    void uploadRejectsEmptyFile() throws Exception {
        String studentToken = token("student@example.com", "Student@123");
        Item item = createItem();

        MockMultipartFile empty = new MockMultipartFile(
                "file", "empty.png", "image/png", new byte[0]);

        mockMvc.perform(multipart("/api/items/" + item.getId() + "/image")
                .file(empty)
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadRejectsNonImageContentType() throws Exception {
        String studentToken = token("student@example.com", "Student@123");
        Item item = createItem();

        MockMultipartFile file = new MockMultipartFile(
                "file", "document.png", "application/pdf",
                "not an image".getBytes());

        mockMvc.perform(multipart("/api/items/" + item.getId() + "/image")
                .file(file)
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadRejectsUnsupportedExtension() throws Exception {
        String studentToken = token("student@example.com", "Student@123");
        Item item = createItem();

        MockMultipartFile file = new MockMultipartFile(
                "file", "document.pdf", "image/png",
                new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/items/" + item.getId() + "/image")
                .file(file)
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadRejectsFileLargerThanFiveMb() throws Exception {
        String studentToken = token("student@example.com", "Student@123");
        Item item = createItem();

        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png",
                new byte[5 * 1024 * 1024 + 1]);

        mockMvc.perform(multipart("/api/items/" + item.getId() + "/image")
                .file(file)
                .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fileEndpointRejectsInvalidFilename() throws Exception {
        mockMvc.perform(get("/api/files/../secret.png"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fileEndpointReturnsNotFoundForMissingImage() throws Exception {
        mockMvc.perform(get("/api/files/missing-" + UUID.randomUUID() + ".png"))
                .andExpect(status().isNotFound());
    }
}
