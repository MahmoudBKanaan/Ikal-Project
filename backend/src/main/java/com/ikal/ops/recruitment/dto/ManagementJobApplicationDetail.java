package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.time.Instant;
import java.util.UUID;

/** Restricted applicant detail; CV contents remain behind the File module download boundary. */
public record ManagementJobApplicationDetail(
        UUID id,
        UUID jobPostId,
        String applicantName,
        String applicantEmail,
        String applicantPhone,
        UUID cvFileId,
        String coverLetter,
        JobApplicationStatus status,
        Instant submittedAt) {
}
