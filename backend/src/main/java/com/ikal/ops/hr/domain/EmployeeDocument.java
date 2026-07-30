package com.ikal.ops.hr.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Metadata-only link to a private File module asset; document bytes never enter HR tables. */
@Entity
@Table(name = "employee_documents")
public class EmployeeDocument extends IkalScopedEntity {
    @Column(name = "employee_id", nullable = false, updatable = false)
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 40)
    private DocumentType type;

    @Column(name = "file_id", nullable = false, updatable = false)
    private UUID fileId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private DocumentStatus status;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    protected EmployeeDocument() {
    }

    public EmployeeDocument(UUID ikalCompanyId, UUID employeeId, DocumentType type,
            UUID fileId, LocalDate expiresAt) {
        super(ikalCompanyId);
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.fileId = Objects.requireNonNull(fileId, "fileId is required");
        this.status = DocumentStatus.ACTIVE;
        this.expiresAt = expiresAt;
    }

    public void markExpired() {
        if (status != DocumentStatus.ACTIVE) {
            throw new IllegalStateException("only an active employee document can expire");
        }
        status = DocumentStatus.EXPIRED;
    }

    public void revoke() {
        if (status == DocumentStatus.REVOKED) return;
        status = DocumentStatus.REVOKED;
    }

    public UUID getEmployeeId() { return employeeId; }
    public DocumentType getType() { return type; }
    public UUID getFileId() { return fileId; }
    public DocumentStatus getStatus() { return status; }
    public LocalDate getExpiresAt() { return expiresAt; }
}
