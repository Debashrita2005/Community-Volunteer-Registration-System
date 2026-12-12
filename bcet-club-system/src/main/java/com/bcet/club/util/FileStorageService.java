package com.bcet.club.util;

import com.bcet.club.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Validates and stores uploaded images (club logos, event posters, signatures) safely on disk.
 */
@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 2L * 1024L * 1024L; // 2 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public String storeImage(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BusinessException("Uploaded image must not exceed 2 MB.");
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        String ext = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("Only PNG, JPG, JPEG, and WEBP image files are allowed.");
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BusinessException("Invalid image MIME type. Please upload a valid PNG, JPG, or WEBP image.");
        }

        String safeFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path targetDir = root.resolve(safeFolder).normalize();
        if (!targetDir.startsWith(root)) {
            throw new BusinessException("Invalid upload destination.");
        }

        String filename = UUID.randomUUID() + "." + ext;
        Path destination = targetDir.resolve(filename).normalize();
        if (!destination.startsWith(targetDir)) {
            throw new BusinessException("Invalid file path.");
        }

        try {
            Files.createDirectories(targetDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + safeFolder + "/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file.", ex);
        }
    }

    /**
     * Resolves a stored web upload path (/uploads/...) back to a validated local file path for PDF embedding.
     */
    public Path resolveUploadedFile(String webPath) {
        if (webPath == null || !webPath.startsWith("/uploads/")) {
            return null;
        }
        String relative = webPath.substring("/uploads/".length());
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root) || !Files.isRegularFile(resolved)) {
            return null;
        }
        return resolved;
    }

    private String extractExtension(String filename) {
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
    }
}
