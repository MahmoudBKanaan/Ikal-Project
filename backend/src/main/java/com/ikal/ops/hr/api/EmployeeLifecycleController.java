package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.EmployeeLifecycleResponse;
import com.ikal.ops.hr.service.EmployeeLifecycleQueryService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr/employees")
public class EmployeeLifecycleController {
    private final EmployeeLifecycleQueryService lifecycle;

    public EmployeeLifecycleController(EmployeeLifecycleQueryService lifecycle) {
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle is required");
    }

    @GetMapping("/{employeeId}/lifecycle")
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    @Operation(operationId = "getEmployeeLifecycle")
    public ApiResponse<EmployeeLifecycleResponse> getEmployeeLifecycle(
            @PathVariable UUID employeeId, CurrentUser actor) {
        return ApiResponse.success(lifecycle.get(employeeId, actor));
    }
}
