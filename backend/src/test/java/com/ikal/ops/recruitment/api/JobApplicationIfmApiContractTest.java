package com.ikal.ops.recruitment.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.recruitment.dto.ChangeJobApplicationStatusRequest;
import com.ikal.ops.recruitment.dto.JobApplicationStatusChangeResult;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationDetail;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class JobApplicationIfmApiContractTest {

  @Test
  void exposesCompleteSkbIfmJobApplicationRouteSurface() {
    assertBasePath(RecruitmentApplicationManagementController.class);
    assertBasePath(RecruitmentApplicationDetailController.class);
    assertBasePath(RecruitmentApplicationStatusController.class);

    assertRoute(
        RecruitmentApplicationManagementController.class,
        "search",
        GetMapping.class,
        "",
        "recruitment.application.read");
    assertRoute(
        RecruitmentApplicationDetailController.class,
        "getRecruitmentApplication",
        GetMapping.class,
        "/{id}",
        "recruitment.application.read");
    assertRoute(
        RecruitmentApplicationStatusController.class,
        "changeRecruitmentApplicationStatus",
        PostMapping.class,
        "/{id}/status",
        "recruitment.application.manage");
  }

  @Test
  void ifmApplicationContractsSeparateSearchPiiFromRestrictedDetail() {
    assertThat(componentNames(ManagementJobApplicationSummary.class))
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
        .doesNotContain("cvFileId", "coverLetter", "applicantEmail", "applicantPhone");
    assertThat(componentNames(ManagementJobApplicationDetail.class))
        .containsExactly(
            "id",
            "jobPostId",
            "applicantName",
            "applicantEmail",
            "applicantPhone",
            "cvFileId",
            "coverLetter",
            "status",
            "submittedAt");
    assertThat(componentNames(ChangeJobApplicationStatusRequest.class)).containsExactly("status");
    assertThat(componentNames(JobApplicationStatusChangeResult.class))
        .containsExactly("applicationId", "status", "changedAt");
    assertThat(componentNames(PageResponse.class))
        .contains(
            "content", "page", "size", "totalElements", "totalPages", "hasNext", "hasPrevious");
  }

  @Test
  void ifmApplicationOperationsEnforcePiiScopeAuditAndTypedFilters() throws Exception {
    String searchController =
        source("recruitment/api/RecruitmentApplicationManagementController.java");
    String search = source("recruitment/service/ManagementJobApplicationSearchService.java");
    String summary = source("recruitment/dto/ManagementJobApplicationSummary.java");
    String detail = source("recruitment/service/ManagementJobApplicationDetailService.java");
    String status = source("recruitment/service/JobApplicationStatusChangeService.java");
    String policy = source("security/policy/RecruitmentApplicationPiiPolicy.java");

    assertThat(searchController)
        .contains(
            "UUID jobPostId",
            "JobApplicationStatus status",
            "ApplicationCvScanState cvScanStatus",
            "InterviewStatus interviewStatus",
            "PaginationRequest.of(page, size)");
    assertThat(search)
        .contains(
            "piiPolicy.requireRead(user, user.ikalCompanyId())", "applications.searchManagement(");
    assertThat(summary).contains("CustomerEmailMasker", "CustomerPhoneMasker", "cvPresent");
    assertThat(detail)
        .contains(
            "piiPolicy.requireRead(user, user.ikalCompanyId())",
            "findByIdAndIkalCompanyIdAndDeletedAtIsNull",
            "recruitment.application.pii.read");
    assertThat(status)
        .contains(
            "RequiredScope.ikalCompany(user.ikalCompanyId())",
            "findByIdAndIkalCompanyIdAndDeletedAtIsNull",
            "recordJobApplicationStatusChanged",
            "notifications.statusChanged");
    assertThat(policy).contains("recruitment.application.read", "RequiredScope.ikalCompany");
  }

  private static void assertBasePath(Class<?> controller) {
    assertThat(controller.getAnnotation(RequestMapping.class).value())
        .containsExactly("/api/v1/recruitment/applications");
  }

  private static String[] componentNames(Class<?> type) {
    return Arrays.stream(type.getRecordComponents())
        .map(component -> component.getName())
        .toArray(String[]::new);
  }

  private static void assertRoute(
      Class<?> controller,
      String methodName,
      Class<? extends java.lang.annotation.Annotation> mappingType,
      String path,
      String permission) {
    Method method =
        Arrays.stream(controller.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals(methodName))
            .findFirst()
            .orElseThrow();
    String[] paths =
        mappingType == GetMapping.class
            ? method.getAnnotation(GetMapping.class).value()
            : method.getAnnotation(PostMapping.class).value();
    if (path.isEmpty()) {
      assertThat(paths).isEmpty();
    } else {
      assertThat(paths).containsExactly(path);
    }
    assertThat(method.getAnnotation(PreAuthorize.class).value())
        .isEqualTo("hasAuthority('" + permission + "')");
  }

  private static String source(String relativePath) throws Exception {
    return Files.readString(
        Path.of("src", "main", "java", "com", "ikal", "ops").resolve(relativePath));
  }
}
