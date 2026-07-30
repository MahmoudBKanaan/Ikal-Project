package com.ikal.ops.recruitment.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationDetail;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.RecruitmentApplicationPiiPolicy;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Permissioned, tenant-safe and audited applicant detail read. */
@Service
public class ManagementJobApplicationDetailService {
    private final JobApplicationRepository applications;
    private final RecruitmentApplicationPiiPolicy piiPolicy;
    private final AuditService audit;

    public ManagementJobApplicationDetailService(JobApplicationRepository applications,
            RecruitmentApplicationPiiPolicy piiPolicy, AuditService audit) {
        this.applications = Objects.requireNonNull(applications, "applications is required");
        this.piiPolicy = Objects.requireNonNull(piiPolicy, "piiPolicy is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
    }

    @Transactional
    public ManagementJobApplicationDetail get(UUID id, CurrentUser actor) {
        Objects.requireNonNull(id, "application id is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        piiPolicy.requireRead(user, user.ikalCompanyId());
        JobApplication application = applications
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job_application"));
        audit.record(AuditCommand.of(application.getIkalCompanyId(), null, user.userId(),
                "recruitment.application.pii.read", "JOB_APPLICATION", application.getId()));
        return new ManagementJobApplicationDetail(application.getId(), application.getJobPostId(),
                application.getApplicantName(), application.getApplicantEmail(),
                application.getApplicantPhone(), application.getCvFileId(),
                application.getCoverLetter(), application.getStatus(), application.getSubmittedAt());
    }
}
