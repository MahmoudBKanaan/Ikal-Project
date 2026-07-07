package com.ikal.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    protected UUID id;

    @Column(name = "created_at", nullable = false, updatable = false)
    protected Instant createdAt;

    @Column(name = "created_by", updatable = false)
    protected UUID createdBy;

    @Column(name = "updated_at", nullable = false)
    protected Instant updatedAt;

    @Column(name = "updated_by")
    protected UUID updatedBy;

    @Column(name = "deleted_at")
    protected Instant deletedAt;

    @Column(name = "deleted_by")
    protected UUID deletedBy;

    @Version
    @Column(name = "version", nullable = false)
    protected Long version;

    protected BaseEntity() {
    }

    public void markCreated(UUID userId) {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        this.createdBy = userId;
        this.updatedBy = userId;
    }

    public void markUpdated(UUID userId) {
        this.updatedAt = Instant.now();
        this.updatedBy = userId;
    }

    public void markDeleted(UUID userId) {
        this.deletedAt = Instant.now();
        this.deletedBy = userId;
        markUpdated(userId);
    }

    public void restore(UUID userId) {
        this.deletedAt = null;
        this.deletedBy = null;
        markUpdated(userId);
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public UUID getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public UUID getUpdatedBy() {
        return updatedBy;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public UUID getDeletedBy() {
        return deletedBy;
    }

    public Long getVersion() {
        return version;
    }

    @PrePersist
    protected void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = createdAt;
        }
    }

    @PreUpdate
    protected void preUpdate() {
        updatedAt = Instant.now();
    }
}

