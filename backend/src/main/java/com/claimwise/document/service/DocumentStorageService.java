package com.claimwise.document.service;

import com.claimwise.document.config.DocumentProperties;
import com.claimwise.shared.exception.ApiException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class DocumentStorageService {

    private final Path rootDir;

    public DocumentStorageService(DocumentProperties properties) {
        this.rootDir = Path.of(properties.storagePath()).toAbsolutePath().normalize();
    }

    public String store(UUID claimId, String extension, byte[] bytes) {
        String storageKey = claimId + "/" + UUID.randomUUID() + extension;
        Path target = resolveSafe(storageKey);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
            return storageKey;
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded document.");
        }
    }

    public byte[] readBytes(String storageKey) {
        Path target = resolveSafe(storageKey);
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Stored document file could not be found.");
        }
    }

    public Resource loadAsResource(String storageKey) {
        Path target = resolveSafe(storageKey);
        if (!Files.exists(target)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Stored document file could not be found.");
        }
        return new FileSystemResource(target);
    }

    public void deleteQuietly(String storageKey) {
        try {
            Files.deleteIfExists(resolveSafe(storageKey));
        } catch (IOException ignored) {
        }
    }

    private Path resolveSafe(String storageKey) {
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid document storage path.");
        }
        return resolved;
    }
}
