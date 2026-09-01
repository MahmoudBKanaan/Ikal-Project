package com.ikal.ops.recruitment.api;

import static com.ikal.ops.recruitment.dto.RecruitmentWorkflowDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.UnpagedManagementList;
import com.ikal.ops.recruitment.service.RecruitmentWorkflowService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recruitment")
public class RecruitmentWorkflowController {
  private final RecruitmentWorkflowService workflow;

  public RecruitmentWorkflowController(RecruitmentWorkflowService workflow) {
    this.workflow = workflow;
  }

  @GetMapping("/jobs/{id}/questions")
  @UnpagedManagementList
  @Operation(operationId = "listJobQuestions")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<List<JobQuestionResponse>> listJobQuestions(
      @PathVariable UUID id, CurrentUser user) {
    return ApiResponse.success(workflow.listQuestions(id, user));
  }

  @PostMapping("/jobs/{id}/questions")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(operationId = "createJobQuestion")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobQuestionResponse> createJobQuestion(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody JobQuestionRequest request,
      CurrentUser user) {
    return ApiResponse.success(workflow.createQuestion(id, request, key, user));
  }

  @PatchMapping("/questions/{id}")
  @Operation(operationId = "updateJobQuestion")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<JobQuestionResponse> updateJobQuestion(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody JobQuestionRequest request,
      CurrentUser user) {
    return ApiResponse.success(workflow.updateQuestion(id, request, key, user));
  }

  @DeleteMapping("/questions/{id}")
  @Operation(operationId = "deleteJobQuestion")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<Void> deleteJobQuestion(
      @PathVariable UUID id,
      @RequestParam Long version,
      @RequestHeader("Idempotency-Key") String key,
      CurrentUser user) {
    workflow.deleteQuestion(id, version, key, user);
    return ApiResponse.success(null);
  }

  @PostMapping("/jobs/{id}/questions/reorder")
  @UnpagedManagementList
  @Operation(operationId = "reorderJobQuestions")
  @PreAuthorize("hasAuthority('recruitment.job.manage')")
  public ApiResponse<List<JobQuestionResponse>> reorderJobQuestions(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody JobQuestionReorderRequest request,
      CurrentUser user) {
    return ApiResponse.success(workflow.reorderQuestions(id, request, key, user));
  }

  @GetMapping("/applications/{id}/interviews")
  @Operation(operationId = "listApplicationInterviews")
  @PreAuthorize("hasAuthority('recruitment.application.manage')")
  public ApiResponse<List<InterviewResponse>> listApplicationInterviews(
      @PathVariable UUID id, CurrentUser user) {
    return ApiResponse.success(workflow.listInterviews(id, user));
  }

  @PostMapping("/applications/{id}/interviews")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(operationId = "createApplicationInterview")
  @PreAuthorize("hasAuthority('recruitment.application.manage')")
  public ApiResponse<InterviewResponse> createApplicationInterview(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody InterviewRequest request,
      CurrentUser user) {
    return ApiResponse.success(workflow.createInterview(id, request, key, user));
  }

  @PatchMapping("/interviews/{id}")
  @Operation(operationId = "updateApplicationInterview")
  @PreAuthorize("hasAuthority('recruitment.application.manage')")
  public ApiResponse<InterviewResponse> updateApplicationInterview(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody InterviewRequest request,
      CurrentUser user) {
    return ApiResponse.success(workflow.updateInterview(id, request, key, user));
  }

  @PostMapping("/applications/{id}/messages")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @Operation(operationId = "sendApplicantCommunication")
  @PreAuthorize("hasAuthority('recruitment.application.manage')")
  public ApiResponse<ApplicantCommunicationResponse> sendApplicantCommunication(
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody ApplicantCommunicationRequest request,
      CurrentUser user) {
    return ApiResponse.success(workflow.sendCommunication(id, request, key, user));
  }
}
