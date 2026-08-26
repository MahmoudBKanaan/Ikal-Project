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

  @Column(name = "archived_at")
  private Instant archivedAt;

  @Column(name = "brand_id")
  private UUID brandId;

  @Column(name = "department_id")
  private UUID departmentId;

  @Column(name = "outlet_id")
  private UUID outletId;

  @Column(name = "applications_open_at", nullable = false)
  private Instant applicationsOpenAt;

  @Column(name = "applications_close_at", nullable = false)
  private Instant applicationsCloseAt;

  protected JobPost() {}

  public JobPost(
      UUID ikalCompanyId,
      String titleEn,
      String titleAr,
      String descriptionEn,
      String descriptionAr,
      String requirementsEn,
      String requirementsAr,
      JobType jobType) {
    this(
        ikalCompanyId,
        titleEn,
        titleAr,
        descriptionEn,
        descriptionAr,
        requirementsEn,
        requirementsAr,
        jobType,
        null,
        null,
        null,
        Instant.EPOCH,
        Instant.parse("9999-12-31T23:59:59Z"));
  }

  public JobPost(
      UUID ikalCompanyId,
      String titleEn,
      String titleAr,
      String descriptionEn,
      String descriptionAr,
      String requirementsEn,
      String requirementsAr,
      JobType jobType,
      UUID brandId,
      UUID departmentId,
      UUID outletId,
      Instant applicationsOpenAt,
      Instant applicationsCloseAt) {
    super(ikalCompanyId);
    updateContent(
        titleEn,
        titleAr,
        descriptionEn,
        descriptionAr,
        requirementsEn,
        requirementsAr,
        jobType,
        brandId,
        departmentId,
        outletId,
        applicationsOpenAt,
        applicationsCloseAt);
    status = JobPostStatus.DRAFT;
  }

  public void updateContent(
      String titleEn,
      String titleAr,
      String descriptionEn,
      String descriptionAr,
      String requirementsEn,
      String requirementsAr,
      JobType jobType) {
    updateContent(
        titleEn,
        titleAr,
        descriptionEn,
        descriptionAr,
        requirementsEn,
        requirementsAr,
        jobType,
        brandId,
        departmentId,
        outletId,
        applicationsOpenAt,
        applicationsCloseAt);
  }

  public void updateContent(
      String titleEn,
      String titleAr,
      String descriptionEn,
      String descriptionAr,
      String requirementsEn,
      String requirementsAr,
      JobType jobType,
      UUID brandId,
      UUID departmentId,
      UUID outletId,
      Instant applicationsOpenAt,
      Instant applicationsCloseAt) {
    if (status != null && status != JobPostStatus.DRAFT) {
      throw new IllegalStateException("only DRAFT job posts may be edited");
    }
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
    this.brandId = brandId;
    this.departmentId = departmentId;
    this.outletId = outletId;
    this.applicationsOpenAt =
        Objects.requireNonNull(applicationsOpenAt, "applicationsOpenAt is required");
    this.applicationsCloseAt =
        Objects.requireNonNull(applicationsCloseAt, "applicationsCloseAt is required");
    if (!this.applicationsCloseAt.isAfter(this.applicationsOpenAt)) {
      throw new IllegalArgumentException("applicationsCloseAt must be after applicationsOpenAt");
    }
    refreshNormalizedSearchText();
  }

  public void publish(Instant occurredAt) {
    if (status != JobPostStatus.DRAFT) {
      throw new IllegalStateException("job post must be DRAFT to publish");
    }
    publishedAt = Objects.requireNonNull(occurredAt, "publishedAt is required");
    if (!applicationsCloseAt.isAfter(publishedAt)) {
      throw new IllegalStateException("job application closing date has passed");
    }
    closedAt = null;
    archivedAt = null;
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

  public void archive(Instant occurredAt) {
    if (status != JobPostStatus.DRAFT && status != JobPostStatus.CLOSED) {
      throw new IllegalStateException("job post must be DRAFT or CLOSED to archive");
    }
    archivedAt = Objects.requireNonNull(occurredAt, "archivedAt is required");
    status = JobPostStatus.ARCHIVED;
  }

  public boolean isPubliclyOpen(Instant occurredAt) {
    Instant now = Objects.requireNonNull(occurredAt, "occurredAt is required");
    return status == JobPostStatus.PUBLISHED
        && publishedAt != null
        && !now.isBefore(applicationsOpenAt)
        && now.isBefore(applicationsCloseAt)
        && !isDeleted();
  }

  public void refreshNormalizedSearchText() {
    normalizedSearchText =
        ArabicSearchNormalizer.normalizeForSearch(
            titleAr
                + " "
                + titleEn
                + " "
                + descriptionAr
                + " "
                + descriptionEn
                + " "
                + requirementsAr
                + " "
                + requirementsEn);
  }

  public String getTitleEn() {
    return titleEn;
  }

  public String getTitleAr() {
    return titleAr;
  }

  public String getDescriptionEn() {
    return descriptionEn;
  }

  public String getDescriptionAr() {
    return descriptionAr;
  }

  public String getRequirementsEn() {
    return requirementsEn;
  }

  public String getRequirementsAr() {
    return requirementsAr;
  }

  public String getNormalizedSearchText() {
    return normalizedSearchText;
  }

  public JobType getJobType() {
    return jobType;
  }

  public JobPostStatus getStatus() {
    return status;
  }

  public Instant getPublishedAt() {
    return publishedAt;
  }

  public Instant getClosedAt() {
    return closedAt;
  }

  public Instant getArchivedAt() {
    return archivedAt;
  }

  public UUID getBrandId() {
    return brandId;
  }

  public UUID getDepartmentId() {
    return departmentId;
  }

  public UUID getOutletId() {
    return outletId;
  }

  public Instant getApplicationsOpenAt() {
    return applicationsOpenAt;
  }

  public Instant getApplicationsCloseAt() {
    return applicationsCloseAt;
  }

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
