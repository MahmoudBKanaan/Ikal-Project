package com.ikal.ops.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.time.Instant;
import java.util.UUID;

/** Minimal public receipt that deliberately excludes applicant PII and tenant data. */
public record PublicJobApplicationSubmissionResponse(
        UUID id,
        UUID jobPostId,
        JobApplicationStatus status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant submittedAt) {
}
