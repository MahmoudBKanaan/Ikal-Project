package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.domain.EmployeeCreationOrchestrationStatus;
import java.util.List;
import java.util.UUID;

public record EmployeeCreationOrchestrationResponse(
        EmployeeCreationOrchestrationStatus status,
        UUID employeeId,
        UUID userId,
        UUID assignmentId,
        boolean recoverable,
        List<EmployeeCreationStepResult> steps) {}
