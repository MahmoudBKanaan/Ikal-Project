package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.recruitment.domain.ApplicationCvScanState;
import com.ikal.ops.recruitment.domain.InterviewStatus;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSearchCriteria;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.service.ManagementJobApplicationSearchService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recruitment/applications")
public class RecruitmentApplicationManagementController {
  private final ManagementJobApplicationSearchService applications;

  public RecruitmentApplicationManagementController(
      ManagementJobApplicationSearchService applications) {
    this.applications = Objects.requireNonNull(applications, "applications is required");
  }

  @GetMapping
  @Operation(operationId = "searchRecruitmentApplications")
  @PreAuthorize("hasAuthority('recruitment.application.read')")
  public ApiResponse<PageResponse<ManagementJobApplicationSummary>> search(
      CurrentUser actor,
      @RequestParam(required = false) UUID jobPostId,
      @RequestParam(required = false) JobApplicationStatus status,
      @RequestParam(required = false) Boolean hasCv,
      @RequestParam(required = false) ApplicationCvScanState cvScanStatus,
      @RequestParam(required = false) Boolean hasInterview,
      @RequestParam(required = false) InterviewStatus interviewStatus,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false) String sortDirection) {
    return ApiResponse.success(
        applications.search(
            new ManagementJobApplicationSearchCriteria(
                jobPostId, status, hasCv, cvScanStatus, hasInterview, interviewStatus),
            PaginationRequest.of(page, size),
            sortBy,
            sortDirection,
            actor));
  }
}
