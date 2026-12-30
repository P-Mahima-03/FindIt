package com.findit.service;

import com.findit.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Set;
import java.util.Map;
import java.util.Locale;
import java.io.InputStream;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Map<String,String> MIME_BY_EXT = Map.of("jpg","image/jpeg","jpeg","image/jpeg","png","image/png","webp","image/webp","gif","image/gif");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path rootDir;

    public FileStorageService(@Value("${findit.upload.dir:./uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory", ex);
        }
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please select an image file to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("Image file is too large. Maximum size is 5MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw ApiException.badRequest("Only image files (JPG, PNG, WEBP, GIF) are allowed.");
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.png");
        if (originalName.contains("..")) {
            throw ApiException.badRequest("Invalid file name.");
        }

        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0 && dot < originalName.length() - 1) {
            ext = originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw ApiException.badRequest("Unsupported image format. Allowed: jpg, jpeg, png, webp, gif.");
        }

        if (!MIME_BY_EXT.get(ext).equalsIgnoreCase(contentType)) {
            throw ApiException.badRequest("Image content type does not match the file extension.");
        }
        String filename = UUID.randomUUID() + "." + ext;
        Path target = this.rootDir.resolve(filename).normalize();
        if (!target.startsWith(this.rootDir)) {
            throw ApiException.badRequest("Invalid storage path.");
        }

        try (InputStream input = file.getInputStream()) {
            Files.copy(input, target);
            return filename;
        } catch (IOException ex) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) { }
            throw new IllegalStateException("Failed to save uploaded image.", ex);
        }
    }

    public Resource loadAsResource(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw ApiException.badRequest("Invalid filename");
        }
        try {
            Path file = this.rootDir.resolve(filename).normalize();
            if (!file.startsWith(this.rootDir)) {
                throw ApiException.badRequest("Invalid filename");
            }
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                throw ApiException.notFound("Image not found");
            }
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw ApiException.notFound("Image not found");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw ApiException.notFound("Image not found");
        }
    }

    public void deleteQuietly(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/api/files/")) {
            return;
        }
        String filename = imageUrl.substring("/api/files/".length());
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return;
        }
        try {
            Path file = this.rootDir.resolve(filename).normalize();
            if (file.startsWith(this.rootDir)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException ignored) {
        }
    }
}
