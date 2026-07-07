package com.ikal.ops.organization.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "legal_entity_certificates")
public class LegalEntityCertificate extends BaseEntity {

    @Column(name = "legal_entity_id", nullable = false, updatable = false)
    private UUID legalEntityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 80)
    private CertificateType type;

    @Column(name = "file_secret_ref", nullable = false, length = 512)
    private String fileSecretRef;

    @Column(name = "issued_at", nullable = false)
    private LocalDate issuedAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDate expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private LegalEntityCertificateStatus status;

    protected LegalEntityCertificate() {
    }

    public LegalEntityCertificate(
            UUID legalEntityId,
            CertificateType type,
            String fileSecretRef,
            LocalDate issuedAt,
            LocalDate expiresAt) {
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.fileSecretRef = requireText(fileSecretRef, "fileSecretRef is required");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        requireValidDateRange(this.issuedAt, this.expiresAt);
        this.status = LegalEntityCertificateStatus.ACTIVE;
    }

    public void markActive() {
        this.status = LegalEntityCertificateStatus.ACTIVE;
    }

    public void markExpired() {
        this.status = LegalEntityCertificateStatus.EXPIRED;
    }

    public void replaceWith(String newFileSecretRef) {
        this.fileSecretRef = requireText(newFileSecretRef, "fileSecretRef is required");
        markActive();
    }

    public boolean belongsToLegalEntity(UUID legalEntityId) {
        return this.legalEntityId != null && this.legalEntityId.equals(legalEntityId);
    }

    public boolean isExpiredOn(LocalDate date) {
        return !expiresAt.isAfter(Objects.requireNonNull(date, "date is required"));
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }

    public CertificateType getType() {
        return type;
    }

    public String getFileSecretRef() {
        return fileSecretRef;
    }

    public LocalDate getIssuedAt() {
        return issuedAt;
    }

    public LocalDate getExpiresAt() {
        return expiresAt;
    }

    public LegalEntityCertificateStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static void requireValidDateRange(LocalDate issuedAt, LocalDate expiresAt) {
        if (expiresAt.isBefore(issuedAt)) {
            throw new IllegalArgumentException("expiresAt must be on or after issuedAt");
        }
    }
}
