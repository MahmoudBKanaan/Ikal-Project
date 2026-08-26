package com.ikal.ops.analytics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "report_exports")
public class ReportExport {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID ikalCompanyId;

    @Column(name = "report_code", nullable = false, updatable = false, length = 80)
    private String reportCode;

    @Column(name = "required_permission", nullable = false, updatable = false, length = 100)
    private String requiredPermission;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "file_asset_id", nullable = false, updatable = false)
    private UUID fileAssetId;

    @Column(name = "row_count", nullable = false, updatable = false)
    private long rowCount;

    @Column(name = "requested_by", nullable = false, updatable = false)
    private UUID requestedBy;

    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "request_fingerprint", nullable = false, updatable = false, length = 64)
    private String requestFingerprint;

    @Column(name = "scope_type", nullable = false, updatable = false, length = 40)
    private String scopeType;

    @Column(name = "scope_id", nullable = false, updatable = false)
    private UUID scopeId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    protected ReportExport() {}

    public ReportExport(
            UUID companyId, String reportCode, String requiredPermission, UUID fileAssetId,
            long rowCount, UUID requestedBy, String idempotencyKey, Instant now, Instant expiresAt) {
        this(companyId, reportCode, requiredPermission, fileAssetId, rowCount, requestedBy,
                idempotencyKey, "0".repeat(64), "IKAL_COMPANY", companyId, now, expiresAt);
    }

    public ReportExport(
            UUID companyId, String reportCode, String requiredPermission, UUID fileAssetId,
            long rowCount, UUID requestedBy, String idempotencyKey, String requestFingerprint,
            Instant now, Instant expiresAt) {
        this(companyId, reportCode, requiredPermission, fileAssetId, rowCount, requestedBy,
                idempotencyKey, requestFingerprint, "IKAL_COMPANY", companyId, now, expiresAt);
    }

    public ReportExport(
            UUID companyId, String reportCode, String requiredPermission, UUID fileAssetId,
            long rowCount, UUID requestedBy, String idempotencyKey, String requestFingerprint,
            String scopeType, UUID scopeId, Instant now, Instant expiresAt) {
        this.ikalCompanyId = Objects.requireNonNull(companyId);
        this.reportCode = Objects.requireNonNull(reportCode);
        this.requiredPermission = Objects.requireNonNull(requiredPermission);
        this.fileAssetId = Objects.requireNonNull(fileAssetId);
        if (rowCount < 0) throw new IllegalArgumentException("rowCount must not be negative");
        this.rowCount = rowCount;
        this.requestedBy = Objects.requireNonNull(requestedBy);
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey);
        this.requestFingerprint = Objects.requireNonNull(requestFingerprint);
        this.scopeType = Objects.requireNonNull(scopeType);
        this.scopeId = Objects.requireNonNull(scopeId);
        this.createdAt = Objects.requireNonNull(now);
        this.completedAt = now;
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.status = "READY";
    }

    public UUID getId() { return id; }
    public UUID getIkalCompanyId() { return ikalCompanyId; }
    public String getReportCode() { return reportCode; }
    public String getRequiredPermission() { return requiredPermission; }
    public String getStatus() { return status; }
    public UUID getFileAssetId() { return fileAssetId; }
    public long getRowCount() { return rowCount; }
    public UUID getRequestedBy() { return requestedBy; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getRequestFingerprint() { return requestFingerprint; }
    public String getScopeType() { return scopeType; }
    public UUID getScopeId() { return scopeId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
