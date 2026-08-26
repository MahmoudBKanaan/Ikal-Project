package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.dto.HRRequestResponse;
import com.ikal.ops.hr.service.HRRequestListingService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr/requests")
public class HRRequestManagementController {
    private final HRRequestListingService requests;

    public HRRequestManagementController(HRRequestListingService requests) {
        this.requests = Objects.requireNonNull(requests, "requests is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.request.read')")
    @Operation(operationId = "searchHRRequests")
    public ApiResponse<List<HRRequestResponse>> searchHRRequests(CurrentUser actor,
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) HRRequestStatus status) {
        return ApiResponse.success(requests.list(employeeId, status, actor));
    }
}
