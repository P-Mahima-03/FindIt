package com.findit.service;

import com.findit.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService service;

    @BeforeEach
    void setUp() {
        service = new FileStorageService(tempDir.resolve("uploads").toString());
    }

    @Test
    void storeImageSavesValidImage() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", "image-data".getBytes());

        String filename = service.storeImage(file);

        assertTrue(filename.endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve("uploads").resolve(filename)));
    }

    @Test
    void storeImageRejectsNullFile() {
        assertThrows(ApiException.class, () -> service.storeImage(null));
    }

    @Test
    void storeImageRejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "image/png", new byte[0]);

        assertThrows(ApiException.class, () -> service.storeImage(file));
    }

    @Test
    void storeImageRejectsFileLargerThanFiveMb() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(ApiException.class, () -> service.storeImage(file));
    }

    @Test
    void storeImageRejectsNonImageContentType() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.png", "application/pdf", "data".getBytes());

        assertThrows(ApiException.class, () -> service.storeImage(file));
    }

    @Test
    void storeImageRejectsUnsupportedExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "document.pdf", "image/png", "data".getBytes());

        assertThrows(ApiException.class, () -> service.storeImage(file));
    }

    @Test
    void rejectsMismatchedImageContentType() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/jpeg", new byte[]{1});
        assertThrows(ApiException.class, () -> service.storeImage(file));
    }

    @Test
    void storeImageRejectsInvalidFilename() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../photo.png", "image/png", "data".getBytes());

        assertThrows(ApiException.class, () -> service.storeImage(file));
    }

    @Test
    void loadAsResourceReturnsExistingImage() throws Exception {
        Path image = tempDir.resolve("uploads").resolve("photo.png");
        Files.write(image, "image-data".getBytes());

        Resource resource = service.loadAsResource("photo.png");

        assertTrue(resource.exists());
        assertTrue(resource.isReadable());
    }

    @Test
    void loadAsResourceRejectsInvalidFilename() {
        assertThrows(ApiException.class, () -> service.loadAsResource("../photo.png"));
    }

    @Test
    void rejectsDirectoryAndBlankLookup() {
        assertThrows(ApiException.class, () -> service.loadAsResource(""));
        assertThrows(ApiException.class, () -> service.loadAsResource("."));
    }

    @Test
    void loadAsResourceRejectsMissingImage() {
        assertThrows(ApiException.class, () -> service.loadAsResource("missing.png"));
    }

    @Test
    void deleteQuietlyRemovesStoredImage() throws Exception {
        Path image = tempDir.resolve("uploads").resolve("photo.png");
        Files.write(image, "image-data".getBytes());

        service.deleteQuietly("/api/files/photo.png");

        assertFalse(Files.exists(image));
    }

    @Test
    void deleteQuietlyIgnoresInvalidUrl() throws Exception {
        Path image = tempDir.resolve("uploads").resolve("photo.png");
        Files.write(image, "image-data".getBytes());

        service.deleteQuietly("/invalid/photo.png");

        assertTrue(Files.exists(image));
    }
}
