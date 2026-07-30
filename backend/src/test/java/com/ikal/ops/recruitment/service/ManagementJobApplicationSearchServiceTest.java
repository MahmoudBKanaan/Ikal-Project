package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.RecruitmentApplicationPiiPolicy;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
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
class ManagementJobApplicationSearchServiceTest {
    @Mock private JobApplicationRepository applications;
    @Mock private RecruitmentApplicationPiiPolicy piiPolicy;

    @Test
    void authorizesBeforeSearchingAuthenticatedCompanyWithRequestedFilters() throws Exception {
        CurrentUser actor = actor();
        UUID jobPostId = UUID.randomUUID();
        JobApplication application = application(actor.ikalCompanyId(), jobPostId);
        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        when(applications.searchManagement(actor.ikalCompanyId(), jobPostId,
                JobApplicationStatus.UNDER_REVIEW)).thenReturn(List.of(application));
        ManagementJobApplicationSearchService service =
                new ManagementJobApplicationSearchService(applications, piiPolicy);

        List<ManagementJobApplicationSummary> result = service.search(
                jobPostId, JobApplicationStatus.UNDER_REVIEW, actor);

        InOrder order = inOrder(piiPolicy, applications);
        order.verify(piiPolicy).requireRead(actor, actor.ikalCompanyId());
        order.verify(applications).searchManagement(actor.ikalCompanyId(), jobPostId,
                JobApplicationStatus.UNDER_REVIEW);
        assertThat(result).singleElement().satisfies(summary -> {
            assertThat(summary.id()).isEqualTo(application.getId());
            assertThat(summary.jobPostId()).isEqualTo(jobPostId);
            assertThat(summary.applicantName()).isEqualTo("Applicant");
            assertThat(summary.applicantEmail()).isEqualTo("applicant@example.com");
            assertThat(summary.applicantPhone()).isEqualTo("+966500000000");
            assertThat(summary.status()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
        });
    }

    @Test
    void supportsUnfilteredCompanySearchAndReturnsImmutableList() {
        CurrentUser actor = actor();
        when(applications.searchManagement(actor.ikalCompanyId(), null, null))
                .thenReturn(List.of());
        ManagementJobApplicationSearchService service =
                new ManagementJobApplicationSearchService(applications, piiPolicy);

        List<ManagementJobApplicationSummary> result = service.search(null, null, actor);

        assertThat(result).isEmpty();
        assertThat(org.assertj.core.api.Assertions.catchThrowable(() -> result.add(null)))
                .isInstanceOf(UnsupportedOperationException.class);
        verify(applications).searchManagement(actor.ikalCompanyId(), null, null);
    }

    @Test
    void searchSummaryExcludesCvAndLongFormApplicantContent() {
        assertThat(ManagementJobApplicationSummary.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly("id", "jobPostId", "applicantName", "applicantEmail",
                        "applicantPhone", "status", "submittedAt")
                .doesNotContain("cvFileId", "coverLetter", "ikalCompanyId");
    }

    private static JobApplication application(UUID companyId, UUID jobPostId) throws Exception {
        JobApplication application = new JobApplication(companyId, jobPostId, "Applicant",
                "applicant@example.com", "+966500000000", UUID.randomUUID(),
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
