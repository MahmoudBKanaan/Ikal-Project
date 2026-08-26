package com.ikal.ops.recruitment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.JobApplicationStatusChangeResult;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sole transactional boundary for permissioned, audited job-application status changes. */
@Service
public class JobApplicationStatusChangeService {
    public static final String MANAGE_PERMISSION = "recruitment.application.manage";

    private final JobApplicationRepository applications;
    private final PermissionService permissions;
    private final AuditService audit;
    private final JobApplicationStatusNotificationHook notifications;
    private final Clock clock;

    @Autowired
    public JobApplicationStatusChangeService(JobApplicationRepository applications,
            PermissionService permissions, AuditService audit,
            JobApplicationStatusNotificationHook notifications) {
        this(applications, permissions, audit, notifications, Clock.systemUTC());
    }

    JobApplicationStatusChangeService(JobApplicationRepository applications,
            PermissionService permissions, AuditService audit,
            JobApplicationStatusNotificationHook notifications, Clock clock) {
        this.applications = Objects.requireNonNull(applications, "applications is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
        this.notifications = Objects.requireNonNull(notifications, "notifications is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public JobApplicationStatusChangeResult change(UUID applicationId,
            JobApplicationStatus target, String locale, CurrentUser actor) {
        Objects.requireNonNull(applicationId, "applicationId is required");
        Objects.requireNonNull(target, "target status is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        JobApplication application = applications
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(applicationId, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job_application"));

        JobApplicationStatus previous = application.getStatus();
        if (previous == target) {
            return new JobApplicationStatusChangeResult(application.getId(), previous, clock.instant());
        }
        application.changeStatus(target);
        Instant changedAt = clock.instant();
        audit.recordJobApplicationStatusChanged(application.getIkalCompanyId(), user.userId(),
                application.getId(), application.getJobPostId(), previous.name(), target.name());
        notifications.statusChanged(new JobApplicationStatusChanged(
                application.getId(), application.getApplicantEmail(), normalizeLocale(locale),
                previous, target, user.userId(), changedAt));
        return new JobApplicationStatusChangeResult(application.getId(), target, changedAt);
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) return "en";
        return locale.trim().toLowerCase(Locale.ROOT).startsWith("ar") ? "ar" : "en";
    }
}
