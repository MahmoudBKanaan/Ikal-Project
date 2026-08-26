package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationDetail;
import com.ikal.ops.recruitment.service.ManagementJobApplicationDetailService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recruitment/applications")
public class RecruitmentApplicationDetailController {
    private final ManagementJobApplicationDetailService applications;

    public RecruitmentApplicationDetailController(ManagementJobApplicationDetailService applications) {
        this.applications = Objects.requireNonNull(applications, "applications is required");
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getRecruitmentApplication")
    @PreAuthorize("hasAuthority('recruitment.application.read')")
    public ApiResponse<ManagementJobApplicationDetail> getRecruitmentApplication(@PathVariable UUID id,
            CurrentUser actor) {
        return ApiResponse.success(applications.get(id, actor));
    }
}
