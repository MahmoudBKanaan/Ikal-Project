package com.ikal.ops.content.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.RichTextSanitizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Ordered, bilingual, sanitized content owned by one public Page (SKB v3 section 23.2). */
@Entity
@Table(
        name = "content_blocks",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_content_blocks_page_block_key",
                columnNames = {"page_id", "block_key"}))
public class ContentBlock extends BaseEntity {

    @Column(name = "page_id", nullable = false, updatable = false)
    private UUID pageId;

    @Column(name = "block_key", nullable = false, length = 100)
    private String blockKey;

    @Column(name = "content_en", nullable = false, columnDefinition = "TEXT")
    private String contentEn;

    @Column(name = "content_ar", nullable = false, columnDefinition = "TEXT")
    private String contentAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 50)
    private ContentBlockType type;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ContentBlockStatus status;

    protected ContentBlock() {
    }

    public ContentBlock(
            UUID pageId,
            String blockKey,
            String contentEn,
            String contentAr,
            ContentBlockType type,
            Integer sortOrder) {
        this.pageId = Objects.requireNonNull(pageId, "pageId is required");
        this.blockKey = requireKey(blockKey);
        this.contentEn = sanitizeRequired(contentEn, "contentEn is required");
        this.contentAr = sanitizeRequired(contentAr, "contentAr is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.sortOrder = requireSortOrder(sortOrder);
        this.status = ContentBlockStatus.ACTIVE;
    }

    public void updateContent(String contentEn, String contentAr, ContentBlockType type) {
        String sanitizedEn = sanitizeRequired(contentEn, "contentEn is required");
        String sanitizedAr = sanitizeRequired(contentAr, "contentAr is required");
        ContentBlockType updatedType = Objects.requireNonNull(type, "type is required");
        this.contentEn = sanitizedEn;
        this.contentAr = sanitizedAr;
        this.type = updatedType;
    }

    public void renameKey(String blockKey) {
        this.blockKey = requireKey(blockKey);
    }

    public void changeSortOrder(Integer sortOrder) {
        this.sortOrder = requireSortOrder(sortOrder);
    }

    public void activate() {
        changeStatus(ContentBlockStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(ContentBlockStatus.INACTIVE, reason);
    }

    public void changeStatus(ContentBlockStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == ContentBlockStatus.INACTIVE) {
            requireText(reason, "reason is required");
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Content block cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public UUID getPageId() {
        return pageId;
    }

    public String getBlockKey() {
        return blockKey;
    }

    public String getContentEn() {
        return contentEn;
    }

    public String getContentAr() {
        return contentAr;
    }

    public ContentBlockType getType() {
        return type;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public ContentBlockStatus getStatus() {
        return status;
    }

    @PrePersist
    @PreUpdate
    private void sanitizeContentForPersistence() {
        contentEn = sanitizeRequired(contentEn, "contentEn is required");
        contentAr = sanitizeRequired(contentAr, "contentAr is required");
    }

    private static String sanitizeRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        String sanitized = RichTextSanitizer.sanitizeCmsHtml(value.trim());
        if (!StringUtils.hasText(sanitized)) {
            throw new IllegalArgumentException(message);
        }
        return sanitized;
    }

    private static String requireKey(String value) {
        String key = requireText(value, "blockKey is required");
        if (key.length() > 100) {
            throw new IllegalArgumentException("blockKey exceeds maximum length 100");
        }
        return key;
    }

    private static Integer requireSortOrder(Integer value) {
        if (value == null) {
            throw new NullPointerException("sortOrder is required");
        }
        if (value < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        return value;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
