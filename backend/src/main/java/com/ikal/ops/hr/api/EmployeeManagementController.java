package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.service.EmployeeSearchService;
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
@RequestMapping("/api/v1/hr/employees")
public class EmployeeManagementController {
    private final EmployeeSearchService employees;

    public EmployeeManagementController(EmployeeSearchService employees) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('hr.employee.read')")
    public ApiResponse<List<EmployeeSummary>> search(CurrentUser actor,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(required = false, name = "q") String query) {
        return ApiResponse.success(employees.search(legalEntityId, brandId, status, query, actor));
    }
}
