package com.ikal.ops.recruitment.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.recruitment.domain.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** Bilingual management input; tenant and publication state are server-owned. */
public record CreateJobPostRequest(
    @NotBlank @NoControlCharacters @CodePointLength(max = 255) String titleEn,
    @NotBlank @NoControlCharacters @CodePointLength(max = 255) String titleAr,
    @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String descriptionEn,
    @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String descriptionAr,
    @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String requirementsEn,
    @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String requirementsAr,
    @NotNull JobType jobType,
    UUID brandId,
    UUID departmentId,
    UUID outletId,
    @NotNull Instant applicationsOpenAt,
    @NotNull Instant applicationsCloseAt) {

  public CreateJobPostRequest {
    applicationsOpenAt = applicationsOpenAt == null ? Instant.EPOCH : applicationsOpenAt;
    applicationsCloseAt =
        applicationsCloseAt == null ? Instant.parse("9999-12-31T23:59:59Z") : applicationsCloseAt;
  }

  public CreateJobPostRequest(
      String titleEn,
      String titleAr,
      String descriptionEn,
      String descriptionAr,
      String requirementsEn,
      String requirementsAr,
      JobType jobType) {
    this(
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
}
