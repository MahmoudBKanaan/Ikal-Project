package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.dto.ApplicantCvFileReceipt;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.file.service.ApplicantCvUploadService;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.dto.PublicCvUploadRequest;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Recruitment-to-File-module bridge for public CV upload lifecycle. */
@Service
public class PublicCvUploadService {
  private final JobPostRepository jobs;
  private final ApplicantCvUploadService files;
  private final JobApplicationAbuseProtection abuseProtection;
  private final Clock clock;

  public PublicCvUploadService(
      JobPostRepository jobs,
      ApplicantCvUploadService files,
      JobApplicationAbuseProtection abuseProtection) {
    this(jobs, files, abuseProtection, Clock.systemUTC());
  }

  @org.springframework.beans.factory.annotation.Autowired
  public PublicCvUploadService(
      JobPostRepository jobs,
      ApplicantCvUploadService files,
      JobApplicationAbuseProtection abuseProtection,
      Clock clock) {
    this.jobs = Objects.requireNonNull(jobs, "jobs is required");
    this.files = Objects.requireNonNull(files, "files is required");
    this.abuseProtection = Objects.requireNonNull(abuseProtection, "abuseProtection is required");
    this.clock = Objects.requireNonNull(clock, "clock is required");
  }

  @Transactional
  public ApplicantCvUploadGrant create(PublicCvUploadRequest request, String clientIp) {
    Objects.requireNonNull(request, "request is required");
    abuseProtection.verify(clientIp, request.captchaToken());
    JobPost job =
        jobs.findByIdAndStatusAndDeletedAtIsNull(request.jobPostId(), JobPostStatus.PUBLISHED)
            .filter(candidate -> candidate.isPubliclyOpen(clock.instant()))
            .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
    return files.create(
        job.getIkalCompanyId(),
        request.originalFilename(),
        request.contentType(),
        request.sizeBytes(),
        clientIp);
  }

  public ApplicantCvFileReceipt complete(UUID uploadRequestId, String completionToken) {
    return files.complete(uploadRequestId, completionToken);
  }
}
