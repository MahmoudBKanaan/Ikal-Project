package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.ApplicationCvScanState;
import com.ikal.ops.recruitment.domain.InterviewStatus;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.util.UUID;

public record ManagementJobApplicationSearchCriteria(
    UUID jobPostId,
    JobApplicationStatus status,
    Boolean hasCv,
    ApplicationCvScanState cvScanStatus,
    Boolean hasInterview,
    InterviewStatus interviewStatus) {

  public static ManagementJobApplicationSearchCriteria unfiltered() {
    return new ManagementJobApplicationSearchCriteria(null, null, null, null, null, null);
  }
}
