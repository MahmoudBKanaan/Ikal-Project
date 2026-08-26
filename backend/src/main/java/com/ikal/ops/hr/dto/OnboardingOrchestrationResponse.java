package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.dto.HRWorkflowDtos.OnboardingResponse;

public record OnboardingOrchestrationResponse(
        OnboardingResponse onboarding,
        EmployeeCreationOrchestrationResponse employeeCreation) {}
