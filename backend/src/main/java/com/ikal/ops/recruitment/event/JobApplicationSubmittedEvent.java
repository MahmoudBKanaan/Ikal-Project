package com.ikal.ops.recruitment.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** PII-free integration event emitted after a public application is persisted. */
public record JobApplicationSubmittedEvent(
        UUID applicationId,
        UUID jobPostId,
        UUID ikalCompanyId,
        Instant submittedAt) {

    public JobApplicationSubmittedEvent {
        Objects.requireNonNull(applicationId, "applicationId is required");
        Objects.requireNonNull(jobPostId, "jobPostId is required");
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(submittedAt, "submittedAt is required");
    }
}
