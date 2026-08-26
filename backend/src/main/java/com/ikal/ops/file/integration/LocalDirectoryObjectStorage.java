package com.ikal.ops.file.integration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

/** Dev/test private object store used when MinIO is not bound as {@link PrivateObjectStorage}. */
@Component
@ConditionalOnMissingBean(PrivateObjectStorage.class)
public class LocalDirectoryObjectStorage implements PrivateObjectStorage, PrivateObjectContentReader {
    private final Path root;

    public LocalDirectoryObjectStorage() {
        this(Path.of(System.getProperty("java.io.tmpdir"), "ikal-private-objects"));
    }

    LocalDirectoryObjectStorage(Path root) {
        this.root = root;
    }

    @Override
    public void storePrivate(String storageKey, String contentType, long sizeBytes, InputStream content) {
        try {
            Path target = resolve(storageKey);
            Files.createDirectories(target.getParent());
            Files.copy(content, target);
        } catch (IOException exception) {
            throw new IllegalStateException("private object store failed", exception);
        }
    }

    @Override
    public void deletePrivate(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException exception) {
            throw new IllegalStateException("private object delete failed", exception);
        }
    }

    @Override
    public byte[] readPrivate(String storageKey, long maximumBytes) {
        try {
            byte[] content = Files.readAllBytes(resolve(storageKey));
            if (content.length > maximumBytes) {
                throw new IllegalArgumentException("private object exceeds the permitted size");
            }
            return content;
        } catch (IOException exception) {
            throw new IllegalStateException("private object read failed", exception);
        }
    }

    private Path resolve(String storageKey) {
        if (storageKey == null || storageKey.contains("..") || storageKey.startsWith("/")) {
            throw new IllegalArgumentException("storageKey is invalid");
        }
        return root.resolve(storageKey);
    }
}
