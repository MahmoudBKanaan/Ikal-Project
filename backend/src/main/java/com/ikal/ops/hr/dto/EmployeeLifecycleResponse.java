package com.ikal.ops.hr.dto;

import com.ikal.ops.hr.dto.HRWorkflowDtos.OnboardingResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.TerminationResponse;
import java.util.List;

public record EmployeeLifecycleResponse(
        List<OnboardingResponse> onboarding,
        List<TerminationResponse> terminations) {

    public EmployeeLifecycleResponse {
        onboarding = onboarding == null ? List.of() : List.copyOf(onboarding);
        terminations = terminations == null ? List.of() : List.copyOf(terminations);
    }
}
