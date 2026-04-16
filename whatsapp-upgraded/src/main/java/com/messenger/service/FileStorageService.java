package com.messenger.service;

import com.messenger.exception.MessageException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class FileStorageService {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Value("${app.upload.base-url:http://localhost:8080}")
    private String baseUrl;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp"
    );
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of(
            "video/mp4", "video/mpeg", "video/quicktime", "video/webm"
    );
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024L; // 50 MB

    /**
     * Stores file to local disk and returns its public URL.
     * Directory layout: uploads/images/ and uploads/videos/
     */
    public String storeFile(MultipartFile file) {
        validateFile(file);

        String contentType = file.getContentType();
        String subDir = ALLOWED_IMAGE_TYPES.contains(contentType) ? "images" : "videos";

        try {
            Path uploadPath = Paths.get(uploadDir, subDir);
            Files.createDirectories(uploadPath);

            String originalName = StringUtils.cleanPath(
                    file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
            String extension = getExtension(originalName);
            String uniqueName = UUID.randomUUID() + extension;

            Path targetPath = uploadPath.resolve(uniqueName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            String fileUrl = baseUrl + "/uploads/" + subDir + "/" + uniqueName;
            log.info("File stored: {} → {}", originalName, fileUrl);
            return fileUrl;

        } catch (IOException e) {
            log.error("Failed to store file: {}", e.getMessage());
            throw new MessageException("Could not store file. Please try again.");
        }
    }

    // ── Validation ────────────────────────────────────────────────────────────

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new MessageException("File is empty or missing.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new MessageException("File size exceeds the 50 MB limit.");
        }
        String contentType = file.getContentType();
        if (contentType == null
                || (!ALLOWED_IMAGE_TYPES.contains(contentType)
                    && !ALLOWED_VIDEO_TYPES.contains(contentType))) {
            throw new MessageException(
                    "Unsupported file type: " + contentType +
                    ". Allowed: JPEG, PNG, GIF, WEBP, MP4, MPEG, MOV, WEBM.");
        }
    }

    private String getExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return (dotIndex >= 0) ? filename.substring(dotIndex) : "";
    }
}
