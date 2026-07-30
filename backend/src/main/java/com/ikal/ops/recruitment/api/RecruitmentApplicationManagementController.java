package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.service.ManagementJobApplicationSearchService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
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
    @PreAuthorize("hasAuthority('recruitment.application.read')")
    public ApiResponse<List<ManagementJobApplicationSummary>> search(CurrentUser actor,
            @RequestParam(required = false) UUID jobPostId,
            @RequestParam(required = false) JobApplicationStatus status) {
        return ApiResponse.success(applications.search(jobPostId, status, actor));
    }
}
