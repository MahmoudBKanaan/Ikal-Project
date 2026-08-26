package com.ikal.ops.integration.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

/** Provider account configuration containing only an external secret-store reference. */
@Entity
@Table(name = "integration_accounts")
public class IntegrationAccount extends BaseEntity {
    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID ikalCompanyId;

    @Column(name = "provider_id", nullable = false, updatable = false)
    private UUID providerId;

    @Column(name = "legal_entity_id")
    private UUID legalEntityId;

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "external_account_id", nullable = false, updatable = false, length = 255)
    private String externalAccountId;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @JsonIgnore
    @Column(name = "credential_secret_ref", nullable = false, length = 512)
    private String credentialSecretRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private IntegrationAccountStatus status;

    protected IntegrationAccount() { }

    public IntegrationAccount(UUID ikalCompanyId, UUID providerId, UUID legalEntityId, UUID brandId,
            String externalAccountId, String displayName, String credentialSecretRef) {
        this.ikalCompanyId = Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        this.providerId = Objects.requireNonNull(providerId, "providerId is required");
        this.legalEntityId = legalEntityId;
        this.brandId = brandId;
        this.externalAccountId = requirePlainText(externalAccountId, "externalAccountId", 255);
        this.displayName = requirePlainText(displayName, "displayName", 255);
        this.credentialSecretRef = requireSecretReference(credentialSecretRef);
        this.status = IntegrationAccountStatus.INACTIVE;
    }

    public void rename(String displayName) {
        this.displayName = requirePlainText(displayName, "displayName", 255);
    }

    public void changeScope(UUID legalEntityId, UUID brandId) {
        this.legalEntityId = legalEntityId;
        this.brandId = brandId;
    }

    public void rotateCredential(String credentialSecretRef) {
        this.credentialSecretRef = requireSecretReference(credentialSecretRef);
        if (status == IntegrationAccountStatus.ERROR) status = IntegrationAccountStatus.INACTIVE;
    }

    public void activate() { status = IntegrationAccountStatus.ACTIVE; }
    public void deactivate() { status = IntegrationAccountStatus.INACTIVE; }
    public void markError() { status = IntegrationAccountStatus.ERROR; }

    public void changeStatus(IntegrationAccountStatus status) {
        IntegrationAccountStatus next = Objects.requireNonNull(status, "status is required");
        if (next == IntegrationAccountStatus.ACTIVE) activate();
        else if (next == IntegrationAccountStatus.INACTIVE) deactivate();
        else markError();
    }

    public boolean isActive() {
        return status == IntegrationAccountStatus.ACTIVE && !isDeleted();
    }

    public boolean belongsToLegalEntity(UUID candidate) {
        return legalEntityId != null && legalEntityId.equals(candidate);
    }

    public boolean belongsToBrand(UUID candidate) {
        return brandId != null && brandId.equals(candidate);
    }

    public UUID getIkalCompanyId() { return ikalCompanyId; }
    public UUID getProviderId() { return providerId; }
    public UUID getLegalEntityId() { return legalEntityId; }
    public UUID getBrandId() { return brandId; }
    public String getExternalAccountId() { return externalAccountId; }
    public String getDisplayName() { return displayName; }
    public String getCredentialSecretRef() { return credentialSecretRef; }
    public IntegrationAccountStatus getStatus() { return status; }

    private static String requirePlainText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maxLength
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }

    private static String requireSecretReference(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("credentialSecretRef is required");
        }
        String reference = value.trim();
        if (!reference.matches("secret://\\S+") || reference.length() > 512
                || reference.codePoints().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException(
                    "credentialSecretRef must be an external secret reference");
        }
        return reference;
    }
}
