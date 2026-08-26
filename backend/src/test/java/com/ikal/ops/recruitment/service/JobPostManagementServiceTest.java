package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class JobPostManagementServiceTest {
  @Mock private JobPostRepository jobs;
  @Mock private PermissionService permissions;

  @Test
  void createsBilingualDraftInAuthenticatedManagersCompany() throws Exception {
    CurrentUser actor = actor();
    UUID jobId = UUID.randomUUID();
    when(jobs.save(any(JobPost.class)))
        .thenAnswer(
            invocation -> {
              JobPost job = invocation.getArgument(0);
              setId(job, jobId);
              return job;
            });
    JobPostManagementService service = new JobPostManagementService(jobs, permissions);
    CreateJobPostRequest request =
        new CreateJobPostRequest(
            " Operations Lead ",
            " قائد العمليات ",
            " Lead restaurant operations. ",
            " قيادة عمليات المطعم. ",
            " Five years experience. ",
            " خبرة خمس سنوات. ",
            JobType.FULL_TIME);

    JobPostManagementResponse response = service.create(request, actor);

    verify(permissions)
        .require(actor, "recruitment.job.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
    ArgumentCaptor<JobPost> saved = ArgumentCaptor.forClass(JobPost.class);
    verify(jobs).save(saved.capture());
    assertThat(saved.getValue().getIkalCompanyId()).isEqualTo(actor.ikalCompanyId());
    assertThat(saved.getValue().getStatus()).isEqualTo(JobPostStatus.DRAFT);
    assertThat(saved.getValue().getPublishedAt()).isNull();
    assertThat(saved.getValue().getClosedAt()).isNull();
    assertThat(saved.getValue().getNormalizedSearchText()).isNotBlank();
    assertThat(response.id()).isEqualTo(jobId);
    assertThat(response.titleEn()).isEqualTo("Operations Lead");
    assertThat(response.titleAr()).isEqualTo("قائد العمليات");
    assertThat(response.status()).isEqualTo(JobPostStatus.DRAFT);
    assertThat(response.ikalCompanyId()).isEqualTo(actor.ikalCompanyId());
  }

  @Test
  void createRequestCannotSupplyTenantOrPublicationState() {
    assertThat(CreateJobPostRequest.class.getRecordComponents())
        .extracting(component -> component.getName())
        .containsExactly(
            "titleEn",
            "titleAr",
            "descriptionEn",
            "descriptionAr",
            "requirementsEn",
            "requirementsAr",
            "jobType",
            "brandId",
            "departmentId",
            "outletId",
            "applicationsOpenAt",
            "applicationsCloseAt")
        .doesNotContain("ikalCompanyId", "status", "publishedAt", "closedAt");
  }

  @Test
  void updatesBilingualDraftContentAndTypeWithoutChangingTenant() throws Exception {
    CurrentUser actor = actor();
    UUID id = UUID.randomUUID();
    JobPost job =
        new JobPost(
            actor.ikalCompanyId(),
            "Old title",
            "العنوان القديم",
            "Old description",
            "الوصف القديم",
            "Old requirements",
            "المتطلبات القديمة",
            JobType.PART_TIME);
    setId(job, id);
    when(jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
        .thenReturn(Optional.of(job));
    when(jobs.save(job)).thenReturn(job);
    JobPostManagementService service = new JobPostManagementService(jobs, permissions);

    JobPostManagementResponse response =
        service.update(
            id,
            new UpdateJobPostRequest(
                "New title",
                "العنوان الجديد",
                "New description",
                "الوصف الجديد",
                "New requirements",
                "المتطلبات الجديدة",
                JobType.FULL_TIME),
            actor);

    verify(permissions)
        .require(actor, "recruitment.job.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
    verify(jobs).findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId());
    verify(jobs).save(job);
    assertThat(response.titleEn()).isEqualTo("New title");
    assertThat(response.titleAr()).isEqualTo("العنوان الجديد");
    assertThat(response.jobType()).isEqualTo(JobType.FULL_TIME);
    assertThat(response.ikalCompanyId()).isEqualTo(actor.ikalCompanyId());
    assertThat(response.status()).isEqualTo(JobPostStatus.DRAFT);
    assertThat(response.publishedAt()).isNull();
    assertThat(response.closedAt()).isNull();
    assertThat(job.getNormalizedSearchText()).contains("new title");
  }

  @Test
  void updateRequestCannotSupplyTenantOrLifecycleFields() {
    assertThat(UpdateJobPostRequest.class.getRecordComponents())
        .extracting(component -> component.getName())
        .containsExactly(
            "titleEn",
            "titleAr",
            "descriptionEn",
            "descriptionAr",
            "requirementsEn",
            "requirementsAr",
            "jobType",
            "brandId",
            "departmentId",
            "outletId",
            "applicationsOpenAt",
            "applicationsCloseAt",
            "version")
        .doesNotContain("ikalCompanyId", "status", "publishedAt", "closedAt");
  }

  @Test
  void missingDeletedOrCrossTenantJobUsesNonEnumeratingOutcomeAndIsNotSaved() {
    CurrentUser actor = actor();
    UUID id = UUID.randomUUID();
    when(jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
        .thenReturn(Optional.empty());
    JobPostManagementService service = new JobPostManagementService(jobs, permissions);
    UpdateJobPostRequest request =
        new UpdateJobPostRequest(
            "Title",
            "العنوان",
            "Description",
            "الوصف",
            "Requirements",
            "المتطلبات",
            JobType.CONTRACT);

    assertThat(
            org.assertj.core.api.Assertions.catchThrowable(
                () -> service.update(id, request, actor)))
        .isInstanceOf(NotFoundOrAccessDeniedException.class)
        .hasMessage("job.not_found_or_access_denied");
    verify(jobs, never()).save(any());
  }

  private static CurrentUser actor() {
    return new CurrentUser(
        UUID.randomUUID(),
        UUID.randomUUID(),
        "recruitment-manager",
        Set.of("recruitment.job.manage"),
        Set.of());
  }

  private static void setId(BaseEntity entity, UUID id) throws Exception {
    Field field = BaseEntity.class.getDeclaredField("id");
    field.setAccessible(true);
    field.set(entity, id);
  }
}
