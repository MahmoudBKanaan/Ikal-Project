package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.service.EmployeeCreationService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr/employees")
public class EmployeeCreationController {
    private final EmployeeCreationService employees;

    public EmployeeCreationController(EmployeeCreationService employees) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('hr.employee.manage')")
    public ApiResponse<EmployeeResponse> create(CurrentUser actor,
            @Valid @RequestBody CreateEmployeeRequest request) {
        return ApiResponse.success(employees.create(request, actor));
    }
}
