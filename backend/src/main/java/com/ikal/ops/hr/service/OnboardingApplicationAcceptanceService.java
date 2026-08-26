package com.ikal.ops.hr.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.OnboardingCase;
import com.ikal.ops.hr.dto.HRWorkflowDtos.OnboardingResponse;
import com.ikal.ops.hr.repository.OnboardingCaseRepository;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.service.JobApplicationStatusChangeService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OnboardingApplicationAcceptanceService {
    private final OnboardingCaseRepository onboardings;
    private final JobApplicationStatusChangeService applications;
    private final PermissionService permissions;

    public OnboardingApplicationAcceptanceService(
            OnboardingCaseRepository onboardings,
            JobApplicationStatusChangeService applications,
            PermissionService permissions) {
        this.onboardings = Objects.requireNonNull(onboardings);
        this.applications = Objects.requireNonNull(applications);
        this.permissions = Objects.requireNonNull(permissions);
    }

    @Transactional
    public OnboardingResponse accept(UUID onboardingId, String locale, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor);
        permissions.require(user, EmployeeCreationOrchestrationService.MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        OnboardingCase onboarding = onboardings
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(onboardingId, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("onboarding"));
        if (onboarding.isApplicationAccepted()) return OnboardingResponse.from(onboarding);
        applications.change(
                Objects.requireNonNull(onboarding.getApplicationId()),
                JobApplicationStatus.ACCEPTED,
                locale,
                user);
        onboarding.acceptApplication();
        onboarding.markUpdated(user.userId());
        return OnboardingResponse.from(onboardings.save(onboarding));
    }
}
