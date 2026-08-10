package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.service.JobPostManagementService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    @PreAuthorize("hasAuthority('recruitment.manage')")
    public ApiResponse<List<JobPostManagementResponse>> list(CurrentUser actor) {
        return ApiResponse.success(jobs.list(actor));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('recruitment.manage')")
    public ApiResponse<JobPostManagementResponse> get(@PathVariable UUID id, CurrentUser actor) {
        return ApiResponse.success(jobs.get(id, actor));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('recruitment.manage')")
    public ApiResponse<JobPostManagementResponse> create(CurrentUser actor,
            @Valid @RequestBody CreateJobPostRequest request) {
        return ApiResponse.success(jobs.create(request, actor));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('recruitment.manage')")
    public ApiResponse<JobPostManagementResponse> update(@PathVariable UUID id,
            CurrentUser actor, @Valid @RequestBody UpdateJobPostRequest request) {
        return ApiResponse.success(jobs.update(id, request, actor));
    }
}
