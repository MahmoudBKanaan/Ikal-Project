package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.service.EmployeeSearchService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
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
    @Operation(operationId = "searchEmployees")
    public ApiResponse<PageResponse<EmployeeSummary>> searchEmployees(CurrentUser actor,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID outletId,
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(required = false) EmployeeDocumentExpiryIndicator documentExpiry,
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(employees.search(
                legalEntityId,
                departmentId,
                brandId,
                outletId,
                status,
                documentExpiry,
                query,
                PaginationRequest.of(page, size),
                actor));
    }
}
