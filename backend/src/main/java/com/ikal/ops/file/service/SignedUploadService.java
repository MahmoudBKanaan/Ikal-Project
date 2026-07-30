package com.ikal.ops.file.service;

import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.integration.PrivateUploadUrlSigner;
import com.ikal.ops.file.integration.SignedUploadProperties;
import com.ikal.ops.file.validation.FileSizeValidator;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Creates constrained signed PUT URLs only when optional direct upload is enabled. */
@Service
public class SignedUploadService {
    private final PrivateUploadUrlSigner signer;
    private final SignedUploadProperties properties;
    private final FileSizeValidator sizeValidator;
    private final Clock clock;

    @Autowired
    public SignedUploadService(
            PrivateUploadUrlSigner signer,
            SignedUploadProperties properties,
            FileSizeValidator sizeValidator) {
        this(signer, properties, sizeValidator, Clock.systemUTC());
    }

    SignedUploadService(
            PrivateUploadUrlSigner signer,
            SignedUploadProperties properties,
            FileSizeValidator sizeValidator,
            Clock clock) {
        this.signer = Objects.requireNonNull(signer, "signer is required");
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.sizeValidator = Objects.requireNonNull(sizeValidator, "sizeValidator is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public SignedUploadUrl create(String contentType, long sizeBytes) {
        return createGrant(contentType, sizeBytes).upload();
    }

    public SignedUploadGrant createGrant(String contentType, long sizeBytes) {
        if (!properties.directUploadEnabled()) {
            throw new IllegalStateException("direct upload is disabled");
        }
        String normalizedContentType = requireContentType(contentType);
        sizeValidator.validate(sizeBytes, sizeBytes);
        String storageKey = OpaqueStorageKey.generate();
        Instant expiresAt = clock.instant().plus(properties.signedUploadTtl());
        URI url = Objects.requireNonNull(
                signer.signPrivatePut(storageKey, normalizedContentType, sizeBytes, expiresAt),
                "signed upload URL is required");
        SignedUploadUrl upload = new SignedUploadUrl(
                url,
                expiresAt,
                Map.of("Content-Type", normalizedContentType, "Content-Length", Long.toString(sizeBytes)));
        return new SignedUploadGrant(storageKey, upload);
    }

    private static String requireContentType(String contentType) {
        if (contentType == null) {
            throw new IllegalArgumentException("contentType is required");
        }
        String normalized = contentType.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9!#$&^_.+-]+/[a-z0-9!#$&^_.+-]+")) {
            throw new IllegalArgumentException("contentType must be a concrete MIME media type");
        }
        return normalized;
    }
}
