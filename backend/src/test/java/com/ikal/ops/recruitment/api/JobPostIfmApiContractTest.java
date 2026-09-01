package com.ikal.ops.recruitment.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class JobPostIfmApiContractTest {

  @Test
  void exposesCompleteSkbIfmJobPostRouteSurface() {
    assertThat(RecruitmentJobManagementController.class.getAnnotation(RequestMapping.class).value())
        .containsExactly("/api/v1/recruitment/jobs");

    assertRoute("listRecruitmentJobs", GetMapping.class, "");
    assertRoute("createRecruitmentJob", PostMapping.class, "");
    assertRoute("updateRecruitmentJob", PatchMapping.class, "/{id}");
  }

  @Test
  void ifmJobPostContractsContainBilingualContentAndLifecycleFields() {
    assertThat(componentNames(CreateJobPostRequest.class))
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
            "questions");
    assertThat(componentNames(UpdateJobPostRequest.class))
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
            "version");
    assertThat(componentNames(JobPostManagementResponse.class))
        .containsExactly(
            "id",
            "ikalCompanyId",
            "titleEn",
            "titleAr",
            "descriptionEn",
            "descriptionAr",
            "requirementsEn",
            "requirementsAr",
            "jobType",
            "status",
            "publishedAt",
            "closedAt",
            "archivedAt",
            "brandId",
            "departmentId",
            "outletId",
            "applicationsOpenAt",
            "applicationsCloseAt",
            "version",
            "allowedActions");
    assertThat(componentNames(PageResponse.class))
        .contains(
            "content", "page", "size", "totalElements", "totalPages", "hasNext", "hasPrevious");
  }

  @Test
  void ifmJobPostOperationsEnforceTenantScopeAndServerOwnedWorkflow() throws Exception {
    String controller = source("recruitment/api/RecruitmentJobManagementController.java");
    String service = source("recruitment/service/JobPostManagementService.java");
    String createRequest = source("recruitment/dto/CreateJobPostRequest.java");
    String updateRequest = source("recruitment/dto/UpdateJobPostRequest.java");
    String repository = source("recruitment/repository/JobPostRepository.java");

    assertThat(controller)
        .contains(
            "@Valid @RequestBody CreateJobPostRequest", "@Valid @RequestBody UpdateJobPostRequest");
    assertThat(service)
        .contains(
            "permissions.require(user, MANAGE_PERMISSION",
            "RequiredScope.ikalCompany(user.ikalCompanyId())",
            "findByIdAndIkalCompanyIdAndDeletedAtIsNull");
    assertThat(service)
        .containsPattern("new\\s+JobPost\\s*\\(\\s*user\\.ikalCompanyId\\(\\)");
    assertThat(createRequest).doesNotContain("ikalCompanyId", "status", "publishedAt", "closedAt");
    assertThat(updateRequest).doesNotContain("ikalCompanyId", "status", "publishedAt", "closedAt");
    assertThat(repository)
        .contains(
            "findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc",
            "findByIdAndIkalCompanyIdAndDeletedAtIsNull");
  }

  private static String[] componentNames(Class<?> type) {
    return Arrays.stream(type.getRecordComponents())
        .map(component -> component.getName())
        .toArray(String[]::new);
  }

  private static void assertRoute(
      String methodName,
      Class<? extends java.lang.annotation.Annotation> mappingType,
      String path) {
    Method method =
        Arrays.stream(RecruitmentJobManagementController.class.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals(methodName))
            .findFirst()
            .orElseThrow();
    String[] paths;
    if (mappingType == GetMapping.class) {
      paths = method.getAnnotation(GetMapping.class).value();
    } else if (mappingType == PostMapping.class) {
      paths = method.getAnnotation(PostMapping.class).value();
    } else {
      paths = method.getAnnotation(PatchMapping.class).value();
    }
    if (path.isEmpty()) {
      assertThat(paths).isEmpty();
    } else {
      assertThat(paths).containsExactly(path);
    }
    assertThat(method.getAnnotation(PreAuthorize.class).value())
        .isEqualTo("hasAuthority('recruitment.job.manage')");
  }

  private static String source(String relativePath) throws Exception {
    return Files.readString(
        Path.of("src", "main", "java", "com", "ikal", "ops").resolve(relativePath));
  }
}
