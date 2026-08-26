package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.domain.EmployeeCreationStep;
import com.ikal.ops.hr.domain.EmployeeCreationStepStatus;
import java.util.UUID;

public record EmployeeCreationStepResult(
        EmployeeCreationStep id,
        EmployeeCreationStepStatus status,
        UUID resourceId,
        String errorCode) {}
