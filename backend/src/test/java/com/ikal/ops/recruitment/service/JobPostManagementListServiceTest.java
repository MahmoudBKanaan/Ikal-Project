package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class JobPostManagementListServiceTest {
    @Mock private JobPostRepository jobs;
    @Mock private PermissionService permissions;

    @Test
    void listsTenantJobsIncludingDraftsWithFullBilingualManagementFields() {
        UUID companyId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "recruiter",
                Set.of("recruitment.job.manage"), Set.of());
        JobPost draft = new JobPost(companyId, "Barista", "باريستا", "Description",
                "الوصف", "Requirements", "المتطلبات", JobType.FULL_TIME);
        when(jobs.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(companyId))
                .thenReturn(List.of(draft));

        List<JobPostManagementResponse> result =
                new JobPostManagementService(jobs, permissions).list(actor);

        verify(permissions).require(actor, "recruitment.job.manage",
                RequiredScope.ikalCompany(companyId));
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().titleEn()).isEqualTo("Barista");
        assertThat(result.getFirst().titleAr()).isEqualTo("باريستا");
        assertThat(result.getFirst().status()).isEqualTo(JobPostStatus.DRAFT);
    }

    @Test
    void getsOneTenantScopedManagementJob() {
        UUID companyId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "recruiter",
                Set.of("recruitment.job.manage"), Set.of());
        JobPost draft = new JobPost(companyId, "Barista", "باريستا", "Description",
                "الوصف", "Requirements", "المتطلبات", JobType.FULL_TIME);
        when(jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(jobId, companyId))
                .thenReturn(Optional.of(draft));

        JobPostManagementResponse result =
                new JobPostManagementService(jobs, permissions).get(jobId, actor);

        verify(permissions).require(actor, "recruitment.job.manage",
                RequiredScope.ikalCompany(companyId));
        assertThat(result.titleEn()).isEqualTo("Barista");
    }
}
