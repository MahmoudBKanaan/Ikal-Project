package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.HRRequestDecisionRequest;
import com.ikal.ops.hr.service.HRRequestRejectionService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/hr/requests")
public class HRRequestRejectionController {
    private final HRRequestRejectionService requests;

    public HRRequestRejectionController(HRRequestRejectionService requests) {
        this.requests = Objects.requireNonNull(requests, "requests is required");
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('hr.request.manage')")
    @Operation(operationId = "rejectHRRequest")
    public ApiResponse<HRRequestResponse> rejectHRRequest(@PathVariable UUID id,
            @Valid @RequestBody HRRequestDecisionRequest command, CurrentUser actor) {
        return ApiResponse.success(requests.reject(id, command.reason(), actor));
    }
}
