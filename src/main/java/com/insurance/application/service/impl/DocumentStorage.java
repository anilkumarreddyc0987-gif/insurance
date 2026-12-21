package com.insurance.application.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.application.config.UploadProperties;
import com.insurance.application.exception.BusinessRuleException;

/**
 * Safe storage for claim documents: type allow-list (extension, declared type and file signature),
 * size limit, random stored names (the user's file name is never used on disk) and a folder outside the web root.
 */
@Component
public class DocumentStorage {

    public record Stored(String storedName, String originalName, String contentType, long size) { }

    private static final Map<String, String> TYPES = Map.of(
            "pdf", "application/pdf", "jpg", "image/jpeg", "jpeg", "image/jpeg", "png", "image/png");

    private final Path root;
    private final long maxBytes;

    public DocumentStorage(UploadProperties properties) {
        this.root = Path.of(properties.dir()).toAbsolutePath().normalize();
        this.maxBytes = properties.maxBytes();
    }

    public Stored store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose a file to upload.");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException("The file is too large. The limit is " + (maxBytes / (1024 * 1024)) + " MB.");
        }
        String original = sanitise(file.getOriginalFilename());
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        String type = TYPES.get(ext);
        if (type == null) {
            throw new BusinessRuleException("Only PDF, JPG and PNG files are accepted.");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(8);
            if (!signatureMatches(ext, head)) {
                throw new BusinessRuleException("The file content does not match its type.");
            }
            Files.createDirectories(root);
            String stored = UUID.randomUUID() + "." + ext;
            Path target = root.resolve(stored).normalize();
            if (!target.startsWith(root)) {
                throw new BusinessRuleException("Invalid file name.");
            }
            try (InputStream again = file.getInputStream()) {
                Files.copy(again, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return new Stored(stored, original, type, file.getSize());
        } catch (IOException e) {
            throw new BusinessRuleException("The file could not be saved. Please try again.");
        }
    }

    /** Best-effort removal of a stored file, used when the database record could not be saved. */
    public void delete(String storedName) {
        try {
            Files.deleteIfExists(resolve(storedName));
        } catch (IOException | RuntimeException ignored) {
            // nothing more can be done; the orphan is harmless as it is never linked to a claim
        }
    }

    public Path resolve(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root)) {
            throw new BusinessRuleException("Invalid file reference.");
        }
        return path;
    }

    private static boolean signatureMatches(String ext, byte[] h) {
        if (h.length < 4) {
            return false;
        }
        return switch (ext) {
            case "pdf" -> h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            default -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
        };
    }

    /** Keeps only the file name part and safe characters; used for display and download only. */
    static String sanitise(String name) {
        if (name == null) {
            return "document";
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        return base.isBlank() ? "document" : base.substring(0, Math.min(base.length(), 120));
    }
}
