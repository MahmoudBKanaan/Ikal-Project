package com.ikal.ops.hr.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationRequest;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationResponse;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.service.EmployeeCreationOrchestrationService;
import com.ikal.ops.hr.service.EmployeeCreationService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr/employees")
public class EmployeeCreationController {
  private final EmployeeCreationService employees;
  private final EmployeeCreationOrchestrationService orchestration;

  public EmployeeCreationController(
      EmployeeCreationService employees, EmployeeCreationOrchestrationService orchestration) {
    this.employees = Objects.requireNonNull(employees, "employees is required");
    this.orchestration = Objects.requireNonNull(orchestration, "orchestration is required");
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('hr.employee.manage')")
  @Operation(operationId = "createEmployee")
  public ApiResponse<EmployeeResponse> createEmployee(
      CurrentUser actor, @Valid @RequestBody CreateEmployeeRequest request) {
    return ApiResponse.success(employees.create(request, actor));
  }

  @PostMapping("/orchestration")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('hr.employee.manage')")
  @Operation(operationId = "orchestrateEmployeeCreation")
  public ApiResponse<EmployeeCreationOrchestrationResponse> orchestrateEmployeeCreation(
      CurrentUser actor,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody EmployeeCreationOrchestrationRequest request) {
    return ApiResponse.success(orchestration.create(request, idempotencyKey, actor));
  }

  @PostMapping("/{id}/orchestration")
  @PreAuthorize("hasAuthority('hr.employee.manage')")
  @Operation(operationId = "resumeEmployeeCreation")
  public ApiResponse<EmployeeCreationOrchestrationResponse> resumeEmployeeCreation(
      CurrentUser actor,
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody EmployeeCreationOrchestrationRequest request) {
    return ApiResponse.success(orchestration.resume(id, request, idempotencyKey, actor));
  }
}
