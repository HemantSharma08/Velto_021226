package com.solecraft.product.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.solecraft.exception.BadRequestException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class LocalImageStorageService implements ImageStorageService {

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final Path rootLocation;

    public LocalImageStorageService(@Value("${app.storage.upload-dir:uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(MultipartFile file, String subDirectory) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file must not be empty.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.containsKey(contentType.toLowerCase())) {
            throw new BadRequestException("Unsupported image type. Allowed: JPEG, PNG, WEBP, GIF.");
        }

        String sanitizedSubDir = sanitizeSubDirectory(subDirectory);
        String extension = ALLOWED_CONTENT_TYPES.get(contentType.toLowerCase());
        String filename = UUID.randomUUID() + extension;

        try {
            Path targetDir = rootLocation.resolve(sanitizedSubDir).normalize();
            if (!targetDir.startsWith(rootLocation)) {
                throw new BadRequestException("Invalid upload directory.");
            }
            Files.createDirectories(targetDir);

            Path destination = targetDir.resolve(filename).normalize();
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            }

            return "/uploads/" + sanitizedSubDir + "/" + filename;
        } catch (IOException ex) {
            log.error("Failed to store image file", ex);
            throw new IllegalStateException("Failed to store uploaded image.", ex);
        }
    }

    @Override
    public void delete(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return;
        }
        String relativePath = imageUrl.substring("/uploads/".length());
        Path targetFile = rootLocation.resolve(relativePath).normalize();
        if (!targetFile.startsWith(rootLocation)) {
            return;
        }
        try {
            Files.deleteIfExists(targetFile);
        } catch (IOException ex) {
            log.warn("Could not delete local image file {}: {}", targetFile, ex.getMessage());
        }
    }

    private String sanitizeSubDirectory(String subDirectory) {
        if (subDirectory == null || subDirectory.isBlank()) {
            return "products";
        }
        String cleaned = subDirectory.replaceAll("[^a-zA-Z0-9_-]", "");
        return cleaned.isBlank() ? "products" : cleaned;
    }
}
