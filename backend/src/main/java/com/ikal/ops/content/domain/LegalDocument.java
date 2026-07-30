package com.ikal.ops.content.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.common.validation.RichTextSanitizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Versioned bilingual legal content defined by SKB v3 section 23.5. */
@Entity
@Table(
        name = "legal_documents",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_legal_documents_type_document_version",
                columnNames = {"type", "document_version"}))
public class LegalDocument extends BaseEntity {
    private static final Pattern DOCUMENT_VERSION =
            Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,63}");

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 50)
    private LegalDocumentType type;

    /** SKB business version; named separately from BaseEntity's optimistic-lock version. */
    @Column(name = "document_version", nullable = false, updatable = false, length = 64)
    private String documentVersion;

    @Column(name = "title_en", nullable = false, length = 255)
    private String titleEn;

    @Column(name = "title_ar", nullable = false, length = 255)
    private String titleAr;

    @Column(name = "body_en", nullable = false, columnDefinition = "TEXT")
    private String bodyEn;

    @Column(name = "body_ar", nullable = false, columnDefinition = "TEXT")
    private String bodyAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private LegalDocumentStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected LegalDocument() {
    }

    public LegalDocument(
            LegalDocumentType type,
            String documentVersion,
            String titleEn,
            String titleAr,
            String bodyEn,
            String bodyAr) {
        this.type = Objects.requireNonNull(type, "type is required");
        this.documentVersion = requireDocumentVersion(documentVersion);
        this.titleEn = requirePlainTitle(titleEn, "titleEn is required");
        this.titleAr = requirePlainTitle(titleAr, "titleAr is required");
        this.bodyEn = sanitizeBody(bodyEn, "bodyEn is required");
        this.bodyAr = sanitizeBody(bodyAr, "bodyAr is required");
        this.status = LegalDocumentStatus.DRAFT;
    }

    public void update(
            String documentVersion,
            String titleEn,
            String titleAr,
            String bodyEn,
            String bodyAr) {
        String requestedVersion = requireDocumentVersion(documentVersion);
        if (!this.documentVersion.equals(requestedVersion)) {
            throw new IllegalArgumentException("version is immutable; create a new document version");
        }
        String updatedTitleEn = requirePlainTitle(titleEn, "titleEn is required");
        String updatedTitleAr = requirePlainTitle(titleAr, "titleAr is required");
        String updatedBodyEn = sanitizeBody(bodyEn, "bodyEn is required");
        String updatedBodyAr = sanitizeBody(bodyAr, "bodyAr is required");
        this.titleEn = updatedTitleEn;
        this.titleAr = updatedTitleAr;
        this.bodyEn = updatedBodyEn;
        this.bodyAr = updatedBodyAr;
    }

    public LegalDocument createNextVersion(
            String nextVersion,
            String titleEn,
            String titleAr,
            String bodyEn,
            String bodyAr) {
        String validatedVersion = requireDocumentVersion(nextVersion);
        if (documentVersion.equals(validatedVersion)) {
            throw new IllegalArgumentException("next version must differ from current version");
        }
        return new LegalDocument(type, validatedVersion, titleEn, titleAr, bodyEn, bodyAr);
    }

    public void publish(Instant publishedAt) {
        Instant publicationTime = Objects.requireNonNull(publishedAt, "publishedAt is required");
        transition(LegalDocumentStatus.PUBLISHED);
        this.publishedAt = publicationTime;
    }

    public void moveToDraft() {
        transition(LegalDocumentStatus.DRAFT);
        publishedAt = null;
    }

    public void archive() {
        transition(LegalDocumentStatus.ARCHIVED);
    }

    private void transition(LegalDocumentStatus target) {
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Legal document cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public LegalDocumentType getType() {
        return type;
    }

    public String getDocumentVersion() {
        return documentVersion;
    }

    public String getTitleEn() {
        return titleEn;
    }

    public String getTitleAr() {
        return titleAr;
    }

    public String getBodyEn() {
        return bodyEn;
    }

    public String getBodyAr() {
        return bodyAr;
    }

    public LegalDocumentStatus getStatus() {
        return status;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    @PrePersist
    @PreUpdate
    private void sanitizeBodiesForPersistence() {
        bodyEn = sanitizeBody(bodyEn, "bodyEn is required");
        bodyAr = sanitizeBody(bodyAr, "bodyAr is required");
    }

    private static String requireDocumentVersion(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("version is required");
        }
        String normalized = value.trim();
        if (!DOCUMENT_VERSION.matcher(normalized).matches()) {
            throw new IllegalArgumentException("version must be a version identifier, not content");
        }
        return normalized;
    }

    private static String requirePlainTitle(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        String title = value.trim();
        if (title.length() > 255
                || title.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(title)) {
            throw new IllegalArgumentException(message.replace(" is required", " is invalid"));
        }
        return title;
    }

    private static String sanitizeBody(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        String sanitized = RichTextSanitizer.sanitizeCmsHtml(value.trim());
        if (!StringUtils.hasText(sanitized)) {
            throw new IllegalArgumentException(message);
        }
        return sanitized;
    }
}
