package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.recruitment.service.JobPostManagementService;
import com.ikal.ops.recruitment.service.PublicJobQueryService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import jakarta.persistence.OptimisticLockException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RecruitmentJobLifecycleTest {
  private static final Instant OPEN = Instant.parse("2026-08-23T08:00:00Z");
  private static final Instant CLOSE = Instant.parse("2026-09-23T08:00:00Z");

  @Test
  void publishCloseAndArchiveControlPublicAppearance() {
    JobPost job = job();
    job.publish(OPEN);
    assertThat(job.isPubliclyOpen(OPEN.plusSeconds(1))).isTrue();
    assertThat(job.isPubliclyOpen(CLOSE)).isFalse();
    job.close(OPEN.plusSeconds(2));
    assertThat(job.isPubliclyOpen(OPEN.plusSeconds(3))).isFalse();
    job.archive(OPEN.plusSeconds(4));
    assertThat(job.getStatus()).isEqualTo(JobPostStatus.ARCHIVED);
  }

  @Test
  void publishedContentIsImmutableAndStaleUpdatesConflict() {
    JobPost job = job();
    job.publish(OPEN);
    assertThatThrownBy(
            () ->
                job.updateContent(
                    "Changed",
                    "تغيير",
                    "Description",
                    "الوصف",
                    "Requirements",
                    "المتطلبات",
                    JobType.FULL_TIME))
        .isInstanceOf(IllegalStateException.class);

    JobPost draft = job();
    JobPostRepository jobs = mock(JobPostRepository.class);
    PermissionService permissions = mock(PermissionService.class);
    CurrentUser actor =
        new CurrentUser(
            UUID.randomUUID(),
            draft.getIkalCompanyId(),
            "recruiter",
            Set.of("recruitment.job.manage"),
            Set.of());
    when(jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(draft.getId(), actor.ikalCompanyId()))
        .thenReturn(Optional.of(draft));
    when(permissions.hasPermission(
            actor,
            "recruitment.job.manage",
            com.ikal.ops.security.RequiredScope.ikalCompany(actor.ikalCompanyId())))
        .thenReturn(true);
    JobPostManagementService service = new JobPostManagementService(jobs, permissions);
    UpdateJobPostRequest request =
        new UpdateJobPostRequest(
            "Changed",
            "تغيير",
            "Description",
            "الوصف",
            "Requirements",
            "المتطلبات",
            JobType.FULL_TIME,
            null,
            null,
            null,
            OPEN,
            CLOSE,
            1L);
    assertThatThrownBy(() -> service.update(draft.getId(), request, actor))
        .isInstanceOf(OptimisticLockException.class);
  }

  @Test
  void closedJobDetailUsesTheSameConcealedOutcomeAsAMissingJob() {
    JobPost job = job();
    job.publish(OPEN);
    job.close(OPEN.plusSeconds(1));
    JobPostRepository jobs = mock(JobPostRepository.class);
    when(jobs.findByIdAndStatusAndDeletedAtIsNull(job.getId(), JobPostStatus.PUBLISHED))
        .thenReturn(Optional.of(job));
    PublicJobQueryService service =
        new PublicJobQueryService(jobs, null, Clock.fixed(OPEN.plusSeconds(2), ZoneOffset.UTC));
    assertThatThrownBy(() -> service.getPublished(job.getId(), "en"))
        .isInstanceOf(NotFoundOrAccessDeniedException.class);
  }

  private static JobPost job() {
    JobPost job =
        new JobPost(
            UUID.randomUUID(),
            "Cook",
            "طباخ",
            "Description",
            "الوصف",
            "Requirements",
            "المتطلبات",
            JobType.FULL_TIME,
            null,
            null,
            null,
            OPEN,
            CLOSE);
    try {
      var id = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
      id.setAccessible(true);
      id.set(job, UUID.randomUUID());
      return job;
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError(exception);
    }
  }
}
