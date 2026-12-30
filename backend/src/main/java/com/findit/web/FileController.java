package com.findit.web;

import com.findit.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService storage;

    public FileController(FileStorageService storage) {
        this.storage = storage;
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serve(@PathVariable String filename) {
        Resource resource = storage.loadAsResource(filename);
        String lower=filename.toLowerCase(Locale.ROOT);
        String contentType=lower.endsWith(".png")?"image/png":
                lower.endsWith(".jpg")||lower.endsWith(".jpeg")?"image/jpeg":
                lower.endsWith(".gif")?"image/gif":
                lower.endsWith(".webp")?"image/webp":"application/octet-stream";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic())
                .body(resource);
    }
}
