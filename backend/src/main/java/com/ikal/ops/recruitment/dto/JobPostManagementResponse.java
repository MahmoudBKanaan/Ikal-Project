package com.ikal.ops.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full bilingual management projection for recruitment job posts. */
public record JobPostManagementResponse(
    UUID id,
    UUID ikalCompanyId,
    String titleEn,
    String titleAr,
    String descriptionEn,
    String descriptionAr,
    String requirementsEn,
    String requirementsAr,
    JobType jobType,
    JobPostStatus status,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant publishedAt,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant closedAt,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant archivedAt,
    UUID brandId,
    UUID departmentId,
    UUID outletId,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant applicationsOpenAt,
    @JsonFormat(shape = JsonFormat.Shape.STRING) Instant applicationsCloseAt,
    long version,
    List<String> allowedActions) {
  public JobPostManagementResponse(
      UUID id,
      UUID ikalCompanyId,
      String titleEn,
      String titleAr,
      String descriptionEn,
      String descriptionAr,
      String requirementsEn,
      String requirementsAr,
      JobType jobType,
      JobPostStatus status,
      Instant publishedAt,
      Instant closedAt) {
    this(
        id,
        ikalCompanyId,
        titleEn,
        titleAr,
        descriptionEn,
        descriptionAr,
        requirementsEn,
        requirementsAr,
        jobType,
        status,
        publishedAt,
        closedAt,
        null,
        null,
        null,
        null,
        null,
        null,
        0L,
        List.of());
  }
}
