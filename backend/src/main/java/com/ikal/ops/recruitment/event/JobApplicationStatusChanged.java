package com.ikal.ops.recruitment.event;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Candidate notification hook for the future persisted job-application transition service. */
public record JobApplicationStatusChanged(
        UUID applicationId,
        @JsonIgnore String applicantEmail,
        String locale,
        JobApplicationStatus fromStatus,
        JobApplicationStatus toStatus,
        UUID actorUserId,
        Instant occurredAt) {
    public JobApplicationStatusChanged {
        Objects.requireNonNull(applicationId, "applicationId is required");
        if (applicantEmail == null || applicantEmail.isBlank()) {
            throw new IllegalArgumentException("applicantEmail is required");
        }
        applicantEmail = applicantEmail.trim().toLowerCase(Locale.ROOT);
        locale = normalizeLocale(locale);
        Objects.requireNonNull(fromStatus, "fromStatus is required");
        Objects.requireNonNull(toStatus, "toStatus is required");
        if (fromStatus == toStatus) {
            throw new IllegalArgumentException("status transition must change status");
        }
        Objects.requireNonNull(actorUserId, "actorUserId is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
    }

    private static String normalizeLocale(String value) {
        if (value == null || value.isBlank()) return "en";
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals("en") && !normalized.equals("ar")) {
            throw new IllegalArgumentException("locale is invalid");
        }
        return normalized;
    }

    @Override
    public String toString() {
        return "JobApplicationStatusChanged[applicationId=" + applicationId
                + ", applicantEmail=[REDACTED], locale=" + locale
                + ", fromStatus=" + fromStatus + ", toStatus=" + toStatus
                + ", actorUserId=" + actorUserId + ", occurredAt=" + occurredAt + "]";
    }
}
