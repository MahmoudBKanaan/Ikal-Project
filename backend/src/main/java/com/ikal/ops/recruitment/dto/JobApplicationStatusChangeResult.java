package com.ikal.ops.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.time.Instant;
import java.util.UUID;

/** PII-free management result for an audited application transition. */
public record JobApplicationStatusChangeResult(
        UUID applicationId,
        JobApplicationStatus status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant changedAt) {
}
