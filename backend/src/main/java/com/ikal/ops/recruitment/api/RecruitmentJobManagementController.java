package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.UnpagedManagementList;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobLifecycleRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.service.JobPostManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recruitment/jobs")
public class RecruitmentJobManagementController {
  private final JobPostManagementService jobs;

  public RecruitmentJobManagementController(JobPostManagementService jobs) {
    this.jobs = Objects.requireNonNull(jobs, "jobs is required");
  }

  @GetMapping
  @UnpagedManagementList
  @Operation(operationId = "listRecruitmentJobs")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<List<JobPostManagementResponse>> listRecruitmentJobs(CurrentUser actor) {
    return ApiResponse.success(jobs.list(actor));
  }

  @GetMapping("/{id}")
  @Operation(operationId = "getRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobPostManagementResponse> getRecruitmentJob(
      @PathVariable UUID id, CurrentUser actor) {
    return ApiResponse.success(jobs.get(id, actor));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(operationId = "createRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobPostManagementResponse> createRecruitmentJob(
      CurrentUser actor, @Valid @RequestBody CreateJobPostRequest request) {
    return ApiResponse.success(jobs.create(request, actor));
  }

  @PatchMapping("/{id}")
  @Operation(operationId = "updateRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobPostManagementResponse> updateRecruitmentJob(
      @PathVariable UUID id, CurrentUser actor, @Valid @RequestBody UpdateJobPostRequest request) {
    return ApiResponse.success(jobs.update(id, request, actor));
  }

  @PostMapping("/{id}/publish")
  @Operation(operationId = "publishRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobPostManagementResponse> publishRecruitmentJob(
      @PathVariable UUID id, @Valid @RequestBody JobLifecycleRequest request, CurrentUser actor) {
    return ApiResponse.success(jobs.publish(id, request.version(), actor));
  }

  @PostMapping("/{id}/close")
  @Operation(operationId = "closeRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobPostManagementResponse> closeRecruitmentJob(
      @PathVariable UUID id, @Valid @RequestBody JobLifecycleRequest request, CurrentUser actor) {
    return ApiResponse.success(jobs.close(id, request.version(), actor));
  }

  @PostMapping("/{id}/archive")
  @Operation(operationId = "archiveRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobPostManagementResponse> archiveRecruitmentJob(
      @PathVariable UUID id, @Valid @RequestBody JobLifecycleRequest request, CurrentUser actor) {
    return ApiResponse.success(jobs.archive(id, request.version(), actor));
  }

  @GetMapping("/{id}/preview")
  @Operation(operationId = "previewRecruitmentJob")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<PublicJobResponse> previewRecruitmentJob(
      @PathVariable UUID id, CurrentUser actor) {
    String locale =
        RequestContextHolder.get().map(context -> context.locale()).orElse(ApiMeta.DEFAULT_LOCALE);
    return ApiResponse.success(jobs.preview(id, locale, actor));
  }
}
