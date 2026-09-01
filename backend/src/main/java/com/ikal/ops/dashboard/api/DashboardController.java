package com.ikal.ops.dashboard.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.dashboard.dto.DashboardResponse;
import com.ikal.ops.dashboard.service.DashboardService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = Objects.requireNonNull(dashboard);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(operationId = "getManagementDashboard")
    public ApiResponse<DashboardResponse> get(
            @Parameter(hidden = true) CurrentUser user,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) UUID kitchenId) {
        return ApiResponse.success(dashboard.load(user, legalEntityId, brandId, outletId, kitchenId));
    }
}
