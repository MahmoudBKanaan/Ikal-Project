package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.service.EmployeeDetailService;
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
public class EmployeeDetailController {
    private final EmployeeDetailService employees;

    public EmployeeDetailController(EmployeeDetailService employees) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('hr.employee.sensitive.read')")
    @Operation(operationId = "getEmployee")
    public ApiResponse<EmployeeResponse> getEmployee(@PathVariable UUID id, CurrentUser actor) {
        return ApiResponse.success(employees.get(id, actor));
    }
}
