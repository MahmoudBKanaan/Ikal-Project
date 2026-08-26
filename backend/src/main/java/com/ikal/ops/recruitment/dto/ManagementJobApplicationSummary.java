package com.ikal.ops.recruitment.dto;

import com.ikal.ops.customer.service.CustomerEmailMasker;
import com.ikal.ops.customer.service.CustomerPhoneMasker;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.recruitment.domain.ApplicationCvScanState;
import com.ikal.ops.recruitment.domain.Interview;
import com.ikal.ops.recruitment.domain.InterviewStatus;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Privacy-minimal paged queue row. Contacts are masked; CV file IDs, cover letters, storage keys
 * and signed URLs stay on the detail/download flow.
 */
public record ManagementJobApplicationSummary(
    UUID id,
    UUID jobPostId,
    String applicantName,
    String maskedEmail,
    String maskedPhone,
    JobApplicationStatus status,
    Instant submittedAt,
    boolean cvPresent,
    ApplicationCvScanState cvScanStatus,
    InterviewStatus interviewStatus) {

  /**
   * Compatibility constructor for callers that still pass raw contacts. Values are masked
   * immediately and CV/interview indicators default to absent.
   */
  public ManagementJobApplicationSummary(
      UUID id,
      UUID jobPostId,
      String applicantName,
      String applicantEmail,
      String applicantPhone,
      JobApplicationStatus status,
      Instant submittedAt) {
    this(
        id,
        jobPostId,
        applicantName,
        CustomerEmailMasker.mask(applicantEmail),
        CustomerPhoneMasker.mask(applicantPhone),
        status,
        submittedAt,
        false,
        ApplicationCvScanState.NONE,
        null);
  }

  public static ManagementJobApplicationSummary from(
      JobApplication application, FileAsset cv, Interview interview) {
    boolean cvPresent = application.getCvFileId() != null;
    ApplicationCvScanState scan =
        cvPresent
            ? (cv == null
                ? ApplicationCvScanState.PENDING
                : ApplicationCvScanState.fromFile(cv.getScanStatus()))
            : ApplicationCvScanState.NONE;
    return new ManagementJobApplicationSummary(
        application.getId(),
        application.getJobPostId(),
        application.getApplicantName(),
        CustomerEmailMasker.mask(application.getApplicantEmail()),
        CustomerPhoneMasker.mask(application.getApplicantPhone()),
        application.getStatus(),
        application.getSubmittedAt(),
        cvPresent,
        scan,
        interview == null ? null : interview.getStatus());
  }
}
