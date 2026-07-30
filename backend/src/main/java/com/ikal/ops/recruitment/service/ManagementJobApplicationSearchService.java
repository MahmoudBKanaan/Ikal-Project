package com.ikal.ops.recruitment.service;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.RecruitmentApplicationPiiPolicy;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Restricted, tenant-scoped management search over applicant PII. */
@Service
public class ManagementJobApplicationSearchService {
    private final JobApplicationRepository applications;
    private final RecruitmentApplicationPiiPolicy piiPolicy;

    public ManagementJobApplicationSearchService(JobApplicationRepository applications,
            RecruitmentApplicationPiiPolicy piiPolicy) {
        this.applications = Objects.requireNonNull(applications, "applications is required");
        this.piiPolicy = Objects.requireNonNull(piiPolicy, "piiPolicy is required");
    }

    @Transactional(readOnly = true)
    public List<ManagementJobApplicationSummary> search(UUID jobPostId,
            JobApplicationStatus status, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        piiPolicy.requireRead(user, user.ikalCompanyId());
        return applications.searchManagement(user.ikalCompanyId(), jobPostId, status).stream()
                .map(application -> new ManagementJobApplicationSummary(
                        application.getId(), application.getJobPostId(),
                        application.getApplicantName(), application.getApplicantEmail(),
                        application.getApplicantPhone(), application.getStatus(),
                        application.getSubmittedAt()))
                .toList();
    }
}
