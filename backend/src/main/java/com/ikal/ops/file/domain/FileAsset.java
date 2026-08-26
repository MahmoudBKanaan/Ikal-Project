package com.ikal.ops.file.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.exception.UploadException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Metadata for an uploaded object; binary contents remain in external object storage. */
@Entity
@Table(name = "file_assets")
public class FileAsset extends IkalScopedEntity {

    @Column(name = "legal_entity_id")
    private UUID legalEntityId;

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "safe_display_filename", nullable = false, length = 255)
    private String safeDisplayFilename;

    @Column(name = "storage_key", nullable = false, length = 1024, unique = true)
    private String storageKey;

    @Column(name = "content_type", nullable = false, length = 255)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "sha256", length = 64)
    private String sha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 50)
    private FilePurpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(name = "scan_status", nullable = false, length = 50)
    private FileScanStatus scanStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private FileStatus status;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    protected FileAsset() {
    }

    public FileAsset(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            String originalFilename,
            String safeDisplayFilename,
            String storageKey,
            String contentType,
            long sizeBytes,
            FilePurpose purpose,
            UUID uploadedBy) {
        super(ikalCompanyId);
        this.legalEntityId = legalEntityId;
        this.brandId = brandId;
        if (originalFilename != null && storageKey != null
                && originalFilename.trim().equalsIgnoreCase(storageKey.trim())) {
            throw new IllegalArgumentException("originalFilename must never be used as storageKey");
        }
        this.originalFilename = UploadFilenameSanitizer.sanitizeOriginal(originalFilename);
        this.safeDisplayFilename = UploadFilenameSanitizer.sanitizeDisplay(safeDisplayFilename);
        FileExtensionPolicy.validateMatching(this.originalFilename, this.safeDisplayFilename);
        this.storageKey = OpaqueStorageKey.requireValid(storageKey);
        this.contentType = requireContentType(contentType);
        FileMimeTypePolicy.validate(this.originalFilename, this.contentType);
        if (sizeBytes < 0) {
            throw new IllegalArgumentException("sizeBytes must be non-negative");
        }
        this.sizeBytes = sizeBytes;
        this.purpose = Objects.requireNonNull(purpose, "purpose is required");
        this.uploadedBy = uploadedBy;
        this.uploadedAt = Instant.now();
        this.scanStatus = FileScanStatus.PENDING;
        this.status = FileStatus.PENDING;
    }

    /** Marks a server-generated trusted artifact as immediately usable. */
    public static FileAsset trustedGenerated(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            String originalFilename,
            String safeDisplayFilename,
            String storageKey,
            String contentType,
            long sizeBytes,
            FilePurpose purpose,
            UUID actorId,
            String sha256) {
        FileAsset asset = new FileAsset(
                ikalCompanyId, legalEntityId, brandId, originalFilename, safeDisplayFilename,
                storageKey, contentType, sizeBytes, purpose, actorId);
        asset.sha256 = requireSha256(sha256);
        asset.markClean();
        return asset;
    }

    public void assignSha256(String sha256) {
        this.sha256 = requireSha256(sha256);
    }

    public String getSha256() {
        return sha256;
    }

    private static String requireSha256(String value) {
        if (value == null || !value.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("sha256 must be a 64-character hex digest");
        }
        return value;
    }

    public void markClean() {
        markVirusScanPassed();
    }

    public void markVirusScanPassed() {
        requirePendingScan();
        scanStatus = FileScanStatus.CLEAN;
        status = FileStatus.ACTIVE;
    }

    public void markInfected() {
        requirePendingScan();
        scanStatus = FileScanStatus.INFECTED;
        status = FileStatus.REJECTED;
    }

    public void markScanFailed() {
        markVirusScanFailed();
    }

    public void markVirusScanFailed() {
        requirePendingScan();
        scanStatus = FileScanStatus.FAILED;
        status = FileStatus.QUARANTINED;
    }

    public void delete(UUID actorUserId) {
        status = FileStatus.DELETED;
        super.markDeleted(Objects.requireNonNull(actorUserId, "actorUserId is required"));
    }

    private void requirePendingScan() {
        if (scanStatus != FileScanStatus.PENDING || status != FileStatus.PENDING) {
            throw new IllegalStateException("File scan has already completed");
        }
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getSafeDisplayFilename() {
        return safeDisplayFilename;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public FilePurpose getPurpose() {
        return purpose;
    }

    public FileScanStatus getScanStatus() {
        return scanStatus;
    }

    public boolean isVirusScanPending() {
        return scanStatus == FileScanStatus.PENDING;
    }

    public boolean hasPassedVirusScan() {
        return scanStatus == FileScanStatus.CLEAN && status == FileStatus.ACTIVE;
    }

    public boolean hasVirusScanFailed() {
        return scanStatus == FileScanStatus.FAILED && status == FileStatus.QUARANTINED;
    }

    public void requireVirusScanPassedForDownload() {
        if (isVirusScanPending()) {
            throw UploadException.scanPending();
        }
        if (hasVirusScanFailed() || scanStatus == FileScanStatus.INFECTED) {
            throw UploadException.scanFailed();
        }
        if (!hasPassedVirusScan()) {
            throw UploadException.downloadDenied();
        }
    }

    public FileStatus getStatus() {
        return status;
    }

    public UUID getUploadedBy() {
        return uploadedBy;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    private static String requireContentType(String value) {
        String normalized = requireText(value, "contentType is required", 255)
                .toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9!#$&^_.+-]+/[a-z0-9!#$&^_.+-]+")) {
            throw new IllegalArgumentException("contentType must be a concrete MIME media type");
        }
        return normalized;
    }

    private static String requireText(String value, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException("value exceeds maximum length " + maxLength);
        }
        return trimmed;
    }
}
