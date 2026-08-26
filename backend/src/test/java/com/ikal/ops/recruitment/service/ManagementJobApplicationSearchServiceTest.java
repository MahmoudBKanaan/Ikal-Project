package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.recruitment.domain.ApplicationCvScanState;
import com.ikal.ops.recruitment.domain.InterviewStatus;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSearchCriteria;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.repository.InterviewRepository;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ManagementJobApplicationSearchServiceTest {
  @Mock private JobApplicationRepository applications;
  @Mock private FileAssetRepository files;
  @Mock private InterviewRepository interviews;
  @Mock private RecruitmentApplicationPiiPolicy piiPolicy;

  @Test
  void authorizesCompanyScopeBeforeSearchingMaskedPagedRows() throws Exception {
    CurrentUser actor = actor();
    UUID jobPostId = UUID.randomUUID();
    JobApplication application = application(actor.ikalCompanyId(), jobPostId);
    application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
    PaginationRequest pagination = PaginationRequest.of(0, 20);
    when(applications.searchManagement(
            eq(actor.ikalCompanyId()),
            eq(jobPostId),
            eq(JobApplicationStatus.UNDER_REVIEW),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(application), pagination.toPageable(), 1));
    when(interviews.findAllByApplicationIdInAndIkalCompanyIdAndDeletedAtIsNull(
            List.of(application.getId()), actor.ikalCompanyId()))
        .thenReturn(List.of());
    ManagementJobApplicationSearchService service = service();

    PageResponse<ManagementJobApplicationSummary> result =
        service.search(
            new ManagementJobApplicationSearchCriteria(
                jobPostId, JobApplicationStatus.UNDER_REVIEW, null, null, null, null),
            pagination,
            null,
            null,
            actor);

    InOrder order = inOrder(piiPolicy, applications);
    order.verify(piiPolicy).requireRead(actor, actor.ikalCompanyId());
    order
        .verify(applications)
        .searchManagement(
            eq(actor.ikalCompanyId()),
            eq(jobPostId),
            eq(JobApplicationStatus.UNDER_REVIEW),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            any(Pageable.class));
    assertThat(result.content())
        .singleElement()
        .satisfies(
            summary -> {
              assertThat(summary.id()).isEqualTo(application.getId());
              assertThat(summary.jobPostId()).isEqualTo(jobPostId);
              assertThat(summary.applicantName()).isEqualTo("Applicant");
              assertThat(summary.maskedEmail()).isEqualTo("a***@example.com");
              assertThat(summary.maskedPhone()).isEqualTo("********0000");
              assertThat(summary.status()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
              assertThat(summary.cvPresent()).isTrue();
              assertThat(summary.cvScanStatus()).isEqualTo(ApplicationCvScanState.PENDING);
              assertThat(summary.interviewStatus()).isNull();
            });
    assertThat(result.page()).isZero();
    assertThat(result.size()).isEqualTo(20);
    assertThat(result.totalElements()).isEqualTo(1);
  }

  @Test
  void neverQueriesAnotherCompanyEvenWhenJobPostIdIsForeign() {
    CurrentUser actor = actor();
    UUID foreignJob = UUID.randomUUID();
    PaginationRequest pagination = PaginationRequest.defaults();
    when(applications.searchManagement(
            eq(actor.ikalCompanyId()),
            eq(foreignJob),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));
    PageResponse<ManagementJobApplicationSummary> result =
        service()
            .search(
                new ManagementJobApplicationSearchCriteria(
                    foreignJob, null, null, null, null, null),
                pagination,
                null,
                null,
                actor);

    assertThat(result.content()).isEmpty();
    assertThat(result.totalElements()).isZero();
    verify(applications)
        .searchManagement(
            eq(actor.ikalCompanyId()),
            eq(foreignJob),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            any(Pageable.class));
  }

  @Test
  void mapsCvAndInterviewFiltersIncludingRejectedScanToInfectedFileStatus() {
    CurrentUser actor = actor();
    PaginationRequest pagination = PaginationRequest.of(1, 10);
    when(applications.searchManagement(
            eq(actor.ikalCompanyId()),
            isNull(),
            eq(JobApplicationStatus.INTERVIEW),
            eq(1),
            eq(com.ikal.ops.file.domain.FileScanStatus.INFECTED),
            eq(1),
            eq(InterviewStatus.SCHEDULED),
            any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

    PageResponse<ManagementJobApplicationSummary> result =
        service()
            .search(
                new ManagementJobApplicationSearchCriteria(
                    null,
                    JobApplicationStatus.INTERVIEW,
                    true,
                    ApplicationCvScanState.REJECTED,
                    true,
                    InterviewStatus.SCHEDULED),
                pagination,
                "submittedAt",
                "DESC",
                actor);

    assertThat(result.empty()).isTrue();
    verify(applications)
        .searchManagement(
            eq(actor.ikalCompanyId()),
            isNull(),
            eq(JobApplicationStatus.INTERVIEW),
            eq(1),
            eq(com.ikal.ops.file.domain.FileScanStatus.INFECTED),
            eq(1),
            eq(InterviewStatus.SCHEDULED),
            any(Pageable.class));
  }

  @Test
  void noneCvScanFilterRequiresAbsentCv() {
    CurrentUser actor = actor();
    PaginationRequest pagination = PaginationRequest.defaults();
    when(applications.searchManagement(
            eq(actor.ikalCompanyId()),
            isNull(),
            isNull(),
            eq(0),
            isNull(),
            isNull(),
            isNull(),
            any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

    service()
        .search(
            new ManagementJobApplicationSearchCriteria(
                null, null, null, ApplicationCvScanState.NONE, null, null),
            pagination,
            null,
            null,
            actor);

    verify(applications)
        .searchManagement(
            eq(actor.ikalCompanyId()),
            isNull(),
            isNull(),
            eq(0),
            isNull(),
            isNull(),
            isNull(),
            any(Pageable.class));
  }

  @Test
  void searchSummaryExcludesCvIdentifiersAndLongFormApplicantContent() {
    assertThat(ManagementJobApplicationSummary.class.getRecordComponents())
        .extracting(component -> component.getName())
        .containsExactly(
            "id",
            "jobPostId",
            "applicantName",
            "maskedEmail",
            "maskedPhone",
            "status",
            "submittedAt",
            "cvPresent",
            "cvScanStatus",
            "interviewStatus")
        .doesNotContain(
            "cvFileId", "coverLetter", "ikalCompanyId", "applicantEmail", "applicantPhone");
  }

  @Test
  void stableSortAllowlistRejectsContactFields() {
    assertThat(ManagementJobApplicationSearchService.SORT.isAllowed("submittedAt")).isTrue();
    assertThat(ManagementJobApplicationSearchService.SORT.isAllowed("status")).isTrue();
    assertThat(ManagementJobApplicationSearchService.SORT.isAllowed("applicantName")).isTrue();
    assertThat(ManagementJobApplicationSearchService.SORT.isAllowed("maskedEmail")).isFalse();
    assertThat(ManagementJobApplicationSearchService.SORT.isAllowed("applicantEmail")).isFalse();
    assertThat(ManagementJobApplicationSearchService.SORT.isAllowed("applicantPhone")).isFalse();
    assertThat(ManagementJobApplicationSearchService.SORT.defaultSort().apiField())
        .isEqualTo("submittedAt");
  }

  private ManagementJobApplicationSearchService service() {
    return new ManagementJobApplicationSearchService(applications, files, interviews, piiPolicy);
  }

  private static JobApplication application(UUID companyId, UUID jobPostId) throws Exception {
    JobApplication application =
        new JobApplication(
            companyId,
            jobPostId,
            "Applicant",
            "applicant@example.com",
            "+966500000000",
            UUID.randomUUID(),
            "Private cover letter",
            Instant.parse("2026-07-14T10:00:00Z"));
    Field id = BaseEntity.class.getDeclaredField("id");
    id.setAccessible(true);
    id.set(application, UUID.randomUUID());
    return application;
  }

  private static CurrentUser actor() {
    return new CurrentUser(
        UUID.randomUUID(),
        UUID.randomUUID(),
        "recruiter",
        Set.of("recruitment.application.read"),
        Set.of());
  }
}
