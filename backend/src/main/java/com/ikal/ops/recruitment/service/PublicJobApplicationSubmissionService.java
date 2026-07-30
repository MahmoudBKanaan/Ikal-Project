package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import com.ikal.ops.recruitment.event.JobApplicationSubmittedEvent;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transactional public submission boundary for SKB recruitment applications. */
@Service
public class PublicJobApplicationSubmissionService {
    private final JobPostRepository jobPosts;
    private final JobApplicationRepository applications;
    private final FileAssetRepository files;
    private final JobApplicationAbuseProtection abuseProtection;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Autowired
    public PublicJobApplicationSubmissionService(
            JobPostRepository jobPosts,
            JobApplicationRepository applications,
            FileAssetRepository files,
            JobApplicationAbuseProtection abuseProtection,
            ApplicationEventPublisher events) {
        this(jobPosts, applications, files, abuseProtection, events, Clock.systemUTC());
    }

    PublicJobApplicationSubmissionService(
            JobPostRepository jobPosts,
            JobApplicationRepository applications,
            FileAssetRepository files,
            JobApplicationAbuseProtection abuseProtection,
            ApplicationEventPublisher events,
            Clock clock) {
        this.jobPosts = Objects.requireNonNull(jobPosts, "jobPosts is required");
        this.applications = Objects.requireNonNull(applications, "applications is required");
        this.files = Objects.requireNonNull(files, "files is required");
        this.abuseProtection = Objects.requireNonNull(abuseProtection, "abuseProtection is required");
        this.events = Objects.requireNonNull(events, "events is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public PublicJobApplicationSubmissionResponse submit(
            PublicJobApplicationRequest request, String clientIp) {
        Objects.requireNonNull(request, "request is required");
        abuseProtection.verify(clientIp, request.captchaToken());

        JobPost job = jobPosts.findByIdAndStatusAndDeletedAtIsNull(
                        request.jobPostId(), JobPostStatus.PUBLISHED)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
        validateCv(request.cvFileId(), job.getIkalCompanyId());
        Instant submittedAt = clock.instant();
        JobApplication application = applications.save(new JobApplication(
                job.getIkalCompanyId(),
                job.getId(),
                request.applicantName(),
                request.applicantEmail(),
                request.applicantPhone(),
                request.cvFileId(),
                request.coverLetter(),
                submittedAt));

        events.publishEvent(new JobApplicationSubmittedEvent(
                application.getId(), job.getId(), job.getIkalCompanyId(), submittedAt));
        return new PublicJobApplicationSubmissionResponse(
                application.getId(), application.getJobPostId(),
                application.getStatus(), application.getSubmittedAt());
    }

    private void validateCv(java.util.UUID cvFileId, java.util.UUID ikalCompanyId) {
        if (cvFileId == null) {
            return;
        }
        files.findAccessibleByIdAndIkalCompanyId(cvFileId, ikalCompanyId)
                .filter(file -> file.getPurpose() == FilePurpose.CV)
                .filter(FileAsset::hasPassedVirusScan)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
    }
}
