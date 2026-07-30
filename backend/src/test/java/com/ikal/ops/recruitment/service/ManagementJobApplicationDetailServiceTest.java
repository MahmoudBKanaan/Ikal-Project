package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationDetail;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.RecruitmentApplicationPiiPolicy;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ManagementJobApplicationDetailServiceTest {
    @Mock private JobApplicationRepository applications;
    @Mock private RecruitmentApplicationPiiPolicy piiPolicy;
    @Mock private AuditService audit;

    @Test
    void returnsFullAuthorizedDetailAndAuditsPiiReadWithoutPiiValues() throws Exception {
        CurrentUser actor = actor();
        UUID cvFileId = UUID.randomUUID();
        JobApplication application = application(actor.ikalCompanyId(), cvFileId);
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(application));
        ManagementJobApplicationDetailService service =
                new ManagementJobApplicationDetailService(applications, piiPolicy, audit);

        ManagementJobApplicationDetail result = service.get(application.getId(), actor);

        InOrder order = inOrder(piiPolicy, applications, audit);
        order.verify(piiPolicy).requireRead(actor, actor.ikalCompanyId());
        order.verify(applications).findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                application.getId(), actor.ikalCompanyId());
        AuditCommand expectedAudit = AuditCommand.of(actor.ikalCompanyId(), null, actor.userId(),
                "recruitment.application.pii.read", "JOB_APPLICATION", application.getId());
        order.verify(audit).record(expectedAudit);
        assertThat(result.applicantName()).isEqualTo("Sensitive Applicant");
        assertThat(result.applicantEmail()).isEqualTo("applicant@example.com");
        assertThat(result.applicantPhone()).isEqualTo("+966500000000");
        assertThat(result.cvFileId()).isEqualTo(cvFileId);
        assertThat(result.coverLetter()).isEqualTo("Private cover letter");
        assertThat(result.status()).isEqualTo(JobApplicationStatus.SUBMITTED);
        assertThat(expectedAudit.detailsJson()).isNull();
        assertThat(expectedAudit.toString()).doesNotContain(
                "Sensitive Applicant", "applicant@example.com", "+966500000000",
                cvFileId.toString(), "Private cover letter");
    }

    @Test
    void missingDeletedOrCrossTenantApplicationIsNonEnumeratingAndNotAudited() {
        CurrentUser actor = actor();
        UUID id = UUID.randomUUID();
        when(applications.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
                .thenReturn(Optional.empty());
        ManagementJobApplicationDetailService service =
                new ManagementJobApplicationDetailService(applications, piiPolicy, audit);

        assertThatThrownBy(() -> service.get(id, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("job_application.not_found_or_access_denied");

        verify(piiPolicy).requireRead(actor, actor.ikalCompanyId());
        verify(audit, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void detailExposesCvReferenceButNeverStorageOrDownloadCredentials() {
        assertThat(ManagementJobApplicationDetail.class.getRecordComponents())
                .extracting(component -> component.getName())
                .contains("cvFileId", "coverLetter")
                .doesNotContain("ikalCompanyId", "storageKey", "downloadUrl",
                        "completionToken", "publicCompletionTokenHash");
    }

    private static JobApplication application(UUID companyId, UUID cvFileId) throws Exception {
        JobApplication application = new JobApplication(companyId, UUID.randomUUID(),
                "Sensitive Applicant", "applicant@example.com", "+966500000000", cvFileId,
                "Private cover letter", Instant.parse("2026-07-14T10:00:00Z"));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(application, UUID.randomUUID());
        return application;
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "recruiter",
                Set.of("recruitment.application.read"), Set.of());
    }
}
