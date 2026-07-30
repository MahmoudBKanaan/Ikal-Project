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

/**
 * Shared audit + soft-delete + optimistic-lock fields for mutable entities.
 *
 * <p><strong>Add {@code created_by}, {@code updated_by}, {@code deleted_by}, {@code created_at},
 * {@code updated_at}, {@code deleted_at}, and {@code version} consistently</strong> on every
 * soft-deletable entity table (SKB §34; Flyway V36).
 *
 * <p><strong>Add UUID primary keys for all new tables</strong> — {@code id} is UUID ({@link
 * GenerationType#UUID}; DB {@code DEFAULT uuid_generate_v4()}, SKB §34.2 / V39).
 */
@MappedSuperclass
public abstract class BaseEntity {

    /** Entity primary key (UUID — never sequential numeric). */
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

    /**
     * Soft-delete timestamp (SKB §34.5). Paired with {@link #deletedBy}; both null when active.
     *
     * <p><strong>Add database soft-delete columns to every soft-deletable entity table.</strong>
     */
    @Column(name = "deleted_at")
    protected Instant deletedAt;

    /**
     * Soft-delete actor. Must be set together with {@link #deletedAt} (DB pair CHECKs).
     */
    @Column(name = "deleted_by")
    protected UUID deletedBy;

    /**
     * Optimistic-lock version (SKB §34). Database enforces {@code version >= 0} via {@code
     * ck_&lt;table&gt;_version_non_negative} / domain {@code ikal_optimistic_lock_version}.
     *
     * <p><strong>Add database constraints for optimistic-lock version values.</strong>
     */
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

