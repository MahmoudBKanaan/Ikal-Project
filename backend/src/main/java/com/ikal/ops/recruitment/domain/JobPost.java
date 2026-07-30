package com.ikal.ops.recruitment.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Bilingual, searchable recruitment posting defined by SKB v3 section 24.1. */
@Entity
@Table(name = "job_posts")
public class JobPost extends IkalScopedEntity {
    @Column(name = "title_en", nullable = false, length = 255)
    private String titleEn;

    @Column(name = "title_ar", nullable = false, length = 255)
    private String titleAr;

    @Column(name = "description_en", nullable = false, columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", nullable = false, columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(name = "requirements_en", nullable = false, columnDefinition = "TEXT")
    private String requirementsEn;

    @Column(name = "requirements_ar", nullable = false, columnDefinition = "TEXT")
    private String requirementsAr;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_type", nullable = false, length = 30)
    private JobType jobType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private JobPostStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected JobPost() {
    }

    public JobPost(UUID ikalCompanyId, String titleEn, String titleAr,
            String descriptionEn, String descriptionAr,
            String requirementsEn, String requirementsAr, JobType jobType) {
        super(ikalCompanyId);
        updateContent(titleEn, titleAr, descriptionEn, descriptionAr,
                requirementsEn, requirementsAr, jobType);
        status = JobPostStatus.DRAFT;
    }

    public void updateContent(String titleEn, String titleAr,
            String descriptionEn, String descriptionAr,
            String requirementsEn, String requirementsAr, JobType jobType) {
        String validTitleEn = requireText(titleEn, "titleEn", 255);
        String validTitleAr = requireText(titleAr, "titleAr", 255);
        String validDescriptionEn = requireText(descriptionEn, "descriptionEn", 10000);
        String validDescriptionAr = requireText(descriptionAr, "descriptionAr", 10000);
        String validRequirementsEn = requireText(requirementsEn, "requirementsEn", 10000);
        String validRequirementsAr = requireText(requirementsAr, "requirementsAr", 10000);
        JobType validJobType = Objects.requireNonNull(jobType, "jobType is required");
        this.titleEn = validTitleEn;
        this.titleAr = validTitleAr;
        this.descriptionEn = validDescriptionEn;
        this.descriptionAr = validDescriptionAr;
        this.requirementsEn = validRequirementsEn;
        this.requirementsAr = validRequirementsAr;
        this.jobType = validJobType;
        refreshNormalizedSearchText();
    }

    public void publish(Instant occurredAt) {
        if (status != JobPostStatus.DRAFT) {
            throw new IllegalStateException("job post must be DRAFT to publish");
        }
        publishedAt = Objects.requireNonNull(occurredAt, "publishedAt is required");
        closedAt = null;
        status = JobPostStatus.PUBLISHED;
    }

    public void close(Instant occurredAt) {
        if (status != JobPostStatus.PUBLISHED) {
            throw new IllegalStateException("job post must be PUBLISHED to close");
        }
        Instant closingTime = Objects.requireNonNull(occurredAt, "closedAt is required");
        if (closingTime.isBefore(publishedAt)) {
            throw new IllegalArgumentException("closedAt cannot be before publishedAt");
        }
        closedAt = closingTime;
        status = JobPostStatus.CLOSED;
    }

    public void refreshNormalizedSearchText() {
        normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(
                titleAr + " " + titleEn + " " + descriptionAr + " " + descriptionEn
                        + " " + requirementsAr + " " + requirementsEn);
    }

    public String getTitleEn() { return titleEn; }
    public String getTitleAr() { return titleAr; }
    public String getDescriptionEn() { return descriptionEn; }
    public String getDescriptionAr() { return descriptionAr; }
    public String getRequirementsEn() { return requirementsEn; }
    public String getRequirementsAr() { return requirementsAr; }
    public String getNormalizedSearchText() { return normalizedSearchText; }
    public JobType getJobType() { return jobType; }
    public JobPostStatus getStatus() { return status; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getClosedAt() { return closedAt; }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
