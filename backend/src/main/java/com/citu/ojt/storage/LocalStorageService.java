package com.citu.ojt.storage;

import com.citu.ojt.common.config.StorageProperties;
import com.citu.ojt.common.security.Tokens;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private final Path root;

    public LocalStorageService(StorageProperties properties) {
        this.root = Path.of(properties.localRoot()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to create local storage directory " + root, ex);
        }
    }

    @Override
    public StoredObject store(byte[] content, String originalName, String contentType) {
        String key = UUID.randomUUID() + extension(originalName);
        Path target = resolve(key);

        try {
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to store file", ex);
        }

        return new StoredObject(key, Tokens.sha256(content), content.length);
    }

    @Override
    public InputStream open(String key) {
        try {
            return Files.newInputStream(resolve(key));
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read stored file", ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException ignored) {
            // Best-effort cleanup; the database row is authoritative.
        }
    }

    private Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return path;
    }

    private String extension(String originalName) {
        if (originalName == null) {
            return ".bin";
        }
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return ".bin";
        }
        String extension = originalName.substring(dot + 1)
                .replaceAll("[^A-Za-z0-9]", "")
                .toLowerCase();
        if (extension.isBlank() || extension.length() > 10) {
            return ".bin";
        }
        return "." + extension;
    }
}
