package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.UpdateEmployeeRequest;
import com.ikal.ops.hr.service.EmployeeUpdateService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr/employees")
public class EmployeeUpdateController {
    private final EmployeeUpdateService employees;

    public EmployeeUpdateController(EmployeeUpdateService employees) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.employee.sensitive.update')")
    @Operation(operationId = "updateEmployee")
    public ApiResponse<EmployeeResponse> updateEmployee(@PathVariable UUID id, CurrentUser actor,
            @Valid @RequestBody UpdateEmployeeRequest request) {
        return ApiResponse.success(employees.update(id, request, actor));
    }
}
