package com.findit.web;

import com.findit.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileControllerTest {

    @Mock FileStorageService storage;
    @Mock Resource resource;

    @InjectMocks FileController controller;

    @Test
    void servesPngWithCorrectHeaders() {
        verifyResponse("photo.png", "image/png");
    }

    @Test
    void servesJpgWithCorrectContentType() {
        verifyResponse("photo.jpg", "image/jpeg");
    }

    @Test
    void servesJpegWithCorrectContentType() {
        verifyResponse("photo.jpeg", "image/jpeg");
    }

    @Test
    void servesGifWithCorrectContentType() {
        verifyResponse("photo.gif", "image/gif");
    }

    @Test
    void servesWebpWithCorrectContentType() {
        verifyResponse("photo.webp", "image/webp");
    }

    @Test
    void usesDefaultContentTypeForUnknownExtension() {
        verifyResponse("document.pdf", "application/octet-stream");
    }

    @Test
    void detectsExtensionsWithoutCaseSensitivity() {
        verifyResponse("PHOTO.PNG", "image/png");
    }

    private void verifyResponse(String filename, String expectedType) {
        when(storage.loadAsResource(filename)).thenReturn(resource);

        ResponseEntity<Resource> response = controller.serve(filename);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(MediaType.parseMediaType(expectedType),
                response.getHeaders().getContentType());
        assertEquals("nosniff",
                response.getHeaders().getFirst("X-Content-Type-Options"));
        assertEquals(resource, response.getBody());
        assertNotNull(response.getHeaders().getCacheControl());

        verify(storage).loadAsResource(filename);
    }
}
