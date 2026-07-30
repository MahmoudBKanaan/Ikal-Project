package com.ikal.ops.file.validation;

import com.ikal.ops.common.exception.UploadException;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/** Enforces the configured upload limit and verifies declared size against received bytes. */
@Component
public class FileSizeValidator {
    private final long maximumBytes;

    public FileSizeValidator(
            @Value("${spring.servlet.multipart.max-file-size:10MB}") DataSize maximumSize) {
        this.maximumBytes = Objects.requireNonNull(maximumSize, "maximumSize is required").toBytes();
        if (maximumBytes <= 0) {
            throw new IllegalArgumentException("maximumSize must be positive");
        }
    }

    public void validate(long declaredBytes, long receivedBytes) {
        if (declaredBytes < 0 || receivedBytes < 0) {
            throw new IllegalArgumentException("file size must be non-negative");
        }
        if (declaredBytes > maximumBytes || receivedBytes > maximumBytes) {
            throw UploadException.tooLarge();
        }
        if (declaredBytes != receivedBytes) {
            throw new IllegalArgumentException("received file size does not match declared size");
        }
    }

    public long maximumBytes() {
        return maximumBytes;
    }
}
