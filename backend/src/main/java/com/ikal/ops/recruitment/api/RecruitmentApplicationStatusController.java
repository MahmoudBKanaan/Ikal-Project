package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.recruitment.dto.ChangeJobApplicationStatusRequest;
import com.ikal.ops.recruitment.dto.JobApplicationStatusChangeResult;
import com.ikal.ops.recruitment.service.JobApplicationStatusChangeService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recruitment/applications")
public class RecruitmentApplicationStatusController {
    private final JobApplicationStatusChangeService applications;

    public RecruitmentApplicationStatusController(JobApplicationStatusChangeService applications) {
        this.applications = Objects.requireNonNull(applications, "applications is required");
    }

    @PostMapping("/{id}/status")
    @Operation(operationId = "changeRecruitmentApplicationStatus")
    @PreAuthorize("hasAuthority('recruitment.application.manage')")
    public ApiResponse<JobApplicationStatusChangeResult> changeRecruitmentApplicationStatus(@PathVariable UUID id,
            CurrentUser actor, @Valid @RequestBody ChangeJobApplicationStatusRequest request,
            @RequestHeader(name = "Accept-Language", required = false) String locale) {
        return ApiResponse.success(applications.change(id, request.status(), locale, actor));
    }
}
