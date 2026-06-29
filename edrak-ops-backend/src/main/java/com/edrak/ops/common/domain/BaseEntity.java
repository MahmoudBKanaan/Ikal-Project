package com.edrak.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue
    protected UUID id;

    @Column(nullable = false, updatable = false)
    protected Instant createdAt;

    protected UUID createdBy;
    protected Instant updatedAt;
    protected UUID updatedBy;
    protected Instant deletedAt;
    protected UUID deletedBy;

    @Version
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
}

