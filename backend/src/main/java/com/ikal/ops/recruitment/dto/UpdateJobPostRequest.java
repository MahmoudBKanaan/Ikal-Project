package com.ikal.ops.recruitment.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.recruitment.domain.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Editable job content; tenant and lifecycle fields are intentionally absent. */
public record UpdateJobPostRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String titleEn,
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String titleAr,
        @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String descriptionEn,
        @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String descriptionAr,
        @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String requirementsEn,
        @NotBlank @NoControlCharacters @CodePointLength(max = 10000) String requirementsAr,
        @NotNull JobType jobType) {
}
