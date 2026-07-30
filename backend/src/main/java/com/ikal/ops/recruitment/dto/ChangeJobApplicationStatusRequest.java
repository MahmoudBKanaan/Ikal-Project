package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import jakarta.validation.constraints.NotNull;

/** Server-validated management command; actor, tenant and audit metadata are never client supplied. */
public record ChangeJobApplicationStatusRequest(
        @NotNull JobApplicationStatus status) {
}
