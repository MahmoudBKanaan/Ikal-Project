package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Concealing tenant guard for resources nested under a job application. */
@Service
public class JobApplicationParentAuthorizer {
    private final JobApplicationRepository applications;

    public JobApplicationParentAuthorizer(JobApplicationRepository applications) {
        this.applications = Objects.requireNonNull(applications, "applications is required");
    }

    public void require(UUID applicationId, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        Objects.requireNonNull(applicationId, "applicationId is required"),
                        user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job_application"));
    }
}
