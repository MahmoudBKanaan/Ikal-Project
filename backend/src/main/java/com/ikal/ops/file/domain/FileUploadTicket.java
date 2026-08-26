package com.ikal.ops.file.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Single-use server-side binding between a signed PUT and its validated metadata. */
@Entity
@Table(name = "file_upload_tickets")
public class FileUploadTicket extends IkalScopedEntity {
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;
    @Column(name = "safe_display_filename", nullable = false, length = 255)
    private String safeDisplayFilename;
    @Column(name = "storage_key", nullable = false, unique = true, length = 1024)
    private String storageKey;
    @Column(name = "content_type", nullable = false, length = 255)
    private String contentType;
    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;
    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 50)
    private FilePurpose purpose;
    @Column(name = "uploaded_by")
    private UUID uploadedBy;
    @Column(name = "public_completion_token_hash", length = 64)
    private String publicCompletionTokenHash;
    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private FileUploadTicketStatus status;

    protected FileUploadTicket() {
    }

    public FileUploadTicket(
            UUID companyId, String originalFilename, String safeDisplayFilename,
            String storageKey, String contentType, long sizeBytes, FilePurpose purpose,
            UUID uploadedBy, Instant expiresAt) {
        super(companyId);
        this.originalFilename = Objects.requireNonNull(originalFilename);
        this.safeDisplayFilename = Objects.requireNonNull(safeDisplayFilename);
        this.storageKey = OpaqueStorageKey.requireValid(storageKey);
        this.contentType = Objects.requireNonNull(contentType);
        this.sizeBytes = sizeBytes;
        this.purpose = Objects.requireNonNull(purpose);
        this.uploadedBy = uploadedBy;
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.status = FileUploadTicketStatus.PENDING;
    }

    public void complete(Instant now) {
        if (status != FileUploadTicketStatus.PENDING) {
            throw new IllegalStateException("upload ticket has already been completed");
        }
        if (!Objects.requireNonNull(now).isBefore(expiresAt)) {
            throw new IllegalStateException("upload ticket has expired");
        }
        status = FileUploadTicketStatus.COMPLETED;
    }

    public void abandon(UUID actorId) {
        if (status != FileUploadTicketStatus.PENDING) {
            throw new IllegalStateException("only pending upload tickets can be abandoned");
        }
        markDeleted(Objects.requireNonNull(actorId, "actorId is required"));
    }

    public boolean isExpired(Instant now) {
        return !Objects.requireNonNull(now, "now is required").isBefore(expiresAt);
    }

    public void bindPublicCompletionTokenHash(String tokenHash) {
        if (uploadedBy != null || publicCompletionTokenHash != null
                || tokenHash == null || !tokenHash.matches("[a-f0-9]{64}")) {
            throw new IllegalStateException("public completion token cannot be bound");
        }
        publicCompletionTokenHash = tokenHash;
    }

    public boolean matchesPublicCompletionTokenHash(String candidateHash) {
        if (publicCompletionTokenHash == null || candidateHash == null) {
            return false;
        }
        return java.security.MessageDigest.isEqual(
                publicCompletionTokenHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                candidateHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    public String getOriginalFilename() { return originalFilename; }
    public String getSafeDisplayFilename() { return safeDisplayFilename; }
    public String getStorageKey() { return storageKey; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public FilePurpose getPurpose() { return purpose; }
    public UUID getUploadedBy() { return uploadedBy; }
    public String getPublicCompletionTokenHash() { return publicCompletionTokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public FileUploadTicketStatus getStatus() { return status; }
}
