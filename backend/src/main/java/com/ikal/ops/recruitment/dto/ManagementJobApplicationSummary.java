package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.time.Instant;
import java.util.UUID;

/** Minimized PII-bearing search row; CV and cover letter require the detail flow. */
public record ManagementJobApplicationSummary(
        UUID id,
        UUID jobPostId,
        String applicantName,
        String applicantEmail,
        String applicantPhone,
        JobApplicationStatus status,
        Instant submittedAt) {
}
