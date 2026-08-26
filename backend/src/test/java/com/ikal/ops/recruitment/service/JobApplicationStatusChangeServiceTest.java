package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.JobApplicationStatusChangeResult;
import com.ikal.ops.recruitment.event.JobApplicationStatusChanged;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class JobApplicationStatusChangeServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T14:00:00Z");
    @Mock private JobApplicationRepository applications;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;
    @Mock private JobApplicationStatusNotificationHook notifications;
    private JobApplicationStatusChangeService service;

    @BeforeEach
    void setUp() {
        service = new JobApplicationStatusChangeService(applications, permissions, audit,
                notifications, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void changesStatusAndAuditsPiiFreeMetadataBeforeNotification() throws Exception {
        CurrentUser actor = actor();
        JobApplication application = application(actor.ikalCompanyId());
        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(application));

        JobApplicationStatusChangeResult result = service.change(application.getId(),
                JobApplicationStatus.SHORTLISTED, "ar-SA", actor);

        assertThat(result).isEqualTo(new JobApplicationStatusChangeResult(application.getId(),
                JobApplicationStatus.SHORTLISTED, NOW));
        verify(permissions).require(actor, "recruitment.application.manage",
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        InOrder order = inOrder(audit, notifications);
        order.verify(audit).recordJobApplicationStatusChanged(actor.ikalCompanyId(), actor.userId(),
                application.getId(), application.getJobPostId(), "UNDER_REVIEW", "SHORTLISTED");
        ArgumentCaptor<JobApplicationStatusChanged> event =
                ArgumentCaptor.forClass(JobApplicationStatusChanged.class);
        order.verify(notifications).statusChanged(event.capture());
        assertThat(event.getValue().locale()).isEqualTo("ar");
        assertThat(event.getValue().occurredAt()).isEqualTo(NOW);
    }

    @Test
    void executesCompleteReviewToAcceptanceWorkflowWithAuditAndNotifications()
            throws Exception {
        CurrentUser actor = actor();
        JobApplication application = application(actor.ikalCompanyId());
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(application));

        for (JobApplicationStatus target : new JobApplicationStatus[] {
                JobApplicationStatus.UNDER_REVIEW,
                JobApplicationStatus.SHORTLISTED,
                JobApplicationStatus.INTERVIEW,
                JobApplicationStatus.ACCEPTED}) {
            JobApplicationStatusChangeResult result = service.change(
                    application.getId(), target, "en-SA", actor);
            assertThat(result.status()).isEqualTo(target);
            assertThat(result.changedAt()).isEqualTo(NOW);
        }

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
        verify(audit).recordJobApplicationStatusChanged(
                actor.ikalCompanyId(), actor.userId(), application.getId(),
                application.getJobPostId(), "SUBMITTED", "UNDER_REVIEW");
        verify(audit).recordJobApplicationStatusChanged(
                actor.ikalCompanyId(), actor.userId(), application.getId(),
                application.getJobPostId(), "UNDER_REVIEW", "SHORTLISTED");
        verify(audit).recordJobApplicationStatusChanged(
                actor.ikalCompanyId(), actor.userId(), application.getId(),
                application.getJobPostId(), "SHORTLISTED", "INTERVIEW");
        verify(audit).recordJobApplicationStatusChanged(
                actor.ikalCompanyId(), actor.userId(), application.getId(),
                application.getJobPostId(), "INTERVIEW", "ACCEPTED");

        ArgumentCaptor<JobApplicationStatusChanged> events =
                ArgumentCaptor.forClass(JobApplicationStatusChanged.class);
        verify(notifications, times(4)).statusChanged(events.capture());
        assertThat(events.getAllValues())
                .extracting(event -> event.fromStatus() + "->" + event.toStatus())
                .containsExactly(
                        "SUBMITTED->UNDER_REVIEW",
                        "UNDER_REVIEW->SHORTLISTED",
                        "SHORTLISTED->INTERVIEW",
                        "INTERVIEW->ACCEPTED");
        assertThat(events.getAllValues())
                .allSatisfy(event -> {
                    assertThat(event.locale()).isEqualTo("en");
                    assertThat(event.occurredAt()).isEqualTo(NOW);
                    assertThat(event.toString()).doesNotContain("applicant@example.com");
                });
    }

    @Test
    void sameStatusIsIdempotentAndCreatesNoFalseAuditOrNotification() throws Exception {
        CurrentUser actor = actor();
        JobApplication application = application(actor.ikalCompanyId());
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(application));

        JobApplicationStatusChangeResult result = service.change(application.getId(),
                JobApplicationStatus.SUBMITTED, "en", actor);

        assertThat(result.status()).isEqualTo(JobApplicationStatus.SUBMITTED);
        verify(audit, never()).recordJobApplicationStatusChanged(any(), any(), any(), any(), any(), any());
        verify(notifications, never()).statusChanged(any());
    }

    @Test
    void invalidLifecycleTransitionCreatesNoAuditOrNotification() throws Exception {
        CurrentUser actor = actor();
        JobApplication application = application(actor.ikalCompanyId());
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> service.change(application.getId(),
                JobApplicationStatus.ACCEPTED, "en", actor))
                .isInstanceOf(IllegalStateException.class);

        verify(audit, never()).recordJobApplicationStatusChanged(any(), any(), any(), any(), any(), any());
        verify(notifications, never()).statusChanged(any());
    }

    @Test
    void auditFailurePreventsNotificationPublication() throws Exception {
        CurrentUser actor = actor();
        JobApplication application = application(actor.ikalCompanyId());
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(application));
        doThrow(new IllegalStateException("audit unavailable")).when(audit)
                .recordJobApplicationStatusChanged(actor.ikalCompanyId(), actor.userId(),
                        application.getId(), application.getJobPostId(), "SUBMITTED", "UNDER_REVIEW");

        assertThatThrownBy(() -> service.change(application.getId(),
                JobApplicationStatus.UNDER_REVIEW, "en", actor))
                .isInstanceOf(IllegalStateException.class).hasMessage("audit unavailable");
        verify(notifications, never()).statusChanged(any());
    }

    @Test
    void deniedOrCrossTenantApplicationCannotBeChangedOrAudited() throws Exception {
        CurrentUser denied = actor();
        doThrow(new AccessDeniedException("denied")).when(permissions).require(denied,
                "recruitment.application.manage", RequiredScope.ikalCompany(denied.ikalCompanyId()));
        assertThatThrownBy(() -> service.change(UUID.randomUUID(),
                JobApplicationStatus.UNDER_REVIEW, "en", denied))
                .isInstanceOf(AccessDeniedException.class);
        verify(applications, never()).findByIdAndIkalCompanyIdAndDeletedAtIsNull(any(), any());

        CurrentUser actor = actor();
        UUID missing = UUID.randomUUID();
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                missing, actor.ikalCompanyId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.change(missing,
                JobApplicationStatus.UNDER_REVIEW, "en", actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(audit, never()).recordJobApplicationStatusChanged(any(), any(), any(), any(), any(), any());
    }

    private static JobApplication application(UUID companyId) throws Exception {
        JobApplication application = new JobApplication(companyId, UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(application, UUID.randomUUID());
        return application;
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "recruiter",
                Set.of("recruitment.application.manage"), Set.of());
    }
}
