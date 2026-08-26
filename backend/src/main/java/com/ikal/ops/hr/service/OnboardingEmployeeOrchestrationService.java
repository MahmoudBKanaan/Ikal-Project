package com.ikal.ops.hr.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.EmployeeCreationStep;
import com.ikal.ops.hr.domain.EmployeeCreationStepStatus;
import com.ikal.ops.hr.domain.OnboardingCase;
import com.ikal.ops.hr.domain.OnboardingStatus;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationRequest;
import com.ikal.ops.hr.dto.EmployeeCreationOrchestrationResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.OnboardingResponse;
import com.ikal.ops.hr.dto.OnboardingOrchestrationResponse;
import com.ikal.ops.hr.repository.OnboardingCaseRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OnboardingEmployeeOrchestrationService {
    private final OnboardingCaseRepository onboardings;
    private final EmployeeCreationOrchestrationService employees;
    private final PermissionService permissions;

    public OnboardingEmployeeOrchestrationService(
            OnboardingCaseRepository onboardings,
            EmployeeCreationOrchestrationService employees,
            PermissionService permissions) {
        this.onboardings = Objects.requireNonNull(onboardings);
        this.employees = Objects.requireNonNull(employees);
        this.permissions = Objects.requireNonNull(permissions);
    }

    @Transactional
    public OnboardingOrchestrationResponse execute(
            UUID onboardingId,
            EmployeeCreationOrchestrationRequest request,
            String idempotencyKey,
            CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor);
        permissions.require(user, EmployeeCreationOrchestrationService.MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        OnboardingCase onboarding = onboardings
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(onboardingId, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("onboarding"));
        if (!onboarding.isApplicationAccepted()
                || onboarding.getStatus() == OnboardingStatus.DRAFT
                || onboarding.getStatus() == OnboardingStatus.ACTIVE
                || onboarding.getStatus() == OnboardingStatus.CANCELLED) {
            throw new IllegalStateException("employee creation is not currently allowed");
        }
        EmployeeCreationOrchestrationResponse result = employees.create(
                request, childKey(idempotencyKey), user);
        if (result.employeeId() != null) onboarding.attachEmployee(result.employeeId());
        onboarding.synchronizeOrchestration(
                complete(result, EmployeeCreationStep.DOCUMENTS),
                complete(result, EmployeeCreationStep.ACCOUNT)
                        && complete(result, EmployeeCreationStep.ROLES)
                        && complete(result, EmployeeCreationStep.SCOPES));
        onboarding.markUpdated(user.userId());
        OnboardingCase saved = onboardings.save(onboarding);
        return new OnboardingOrchestrationResponse(OnboardingResponse.from(saved), result);
    }

    private static boolean complete(
            EmployeeCreationOrchestrationResponse result, EmployeeCreationStep step) {
        return result.steps().stream()
                .filter(value -> value.id() == step)
                .anyMatch(value -> value.status() == EmployeeCreationStepStatus.COMPLETED
                        || value.status() == EmployeeCreationStepStatus.SKIPPED);
    }

    private static String childKey(String key) {
        String value = Objects.requireNonNull(key, "Idempotency-Key is required").trim()
                + "-employee";
        return value.length() <= 128 ? value : value.substring(0, 128);
    }
}
