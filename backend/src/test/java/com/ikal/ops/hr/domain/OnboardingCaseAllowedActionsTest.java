package com.ikal.ops.hr.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.hr.dto.HRWorkflowDtos.OnboardingResponse;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OnboardingCaseAllowedActionsTest {
    @Test
    void linkedApplicantMustBeAcceptedBeforeStart() {
        OnboardingCase onboarding = linkedCase();

        assertThat(OnboardingResponse.from(onboarding).allowedActions())
                .containsExactly("ACCEPT_APPLICATION", "CANCEL");
        assertThatThrownBy(() -> onboarding.action(OnboardingAction.START, Instant.EPOCH))
                .isInstanceOf(IllegalStateException.class);

        onboarding.acceptApplication();

        assertThat(OnboardingResponse.from(onboarding).allowedActions())
                .containsExactly("START", "CANCEL");
    }

    @Test
    void checklistAndActionsAdvanceOnlyFromServerState() {
        OnboardingCase onboarding = linkedCase();
        onboarding.acceptApplication();
        onboarding.action(OnboardingAction.START, Instant.EPOCH);

        assertThat(OnboardingResponse.from(onboarding).allowedActions())
                .containsExactly("CREATE_EMPLOYEE", "VERIFY_DOCUMENTS", "PROVISION_ACCESS", "CANCEL");

        onboarding.attachEmployee(UUID.randomUUID());
        onboarding.synchronizeOrchestration(true, true);
        OnboardingResponse ready = OnboardingResponse.from(onboarding);

        assertThat(ready.status()).isEqualTo(OnboardingStatus.READY);
        assertThat(ready.allowedActions()).containsExactly("ACTIVATE", "CANCEL");
        assertThat(ready.checklist())
                .extracting(item -> item.key() + ":" + item.owner() + ":" + item.status())
                .contains("DOCUMENTS:HR_DOCUMENTS:COMPLETED", "ACCOUNT_AND_ACCESS:SECURITY:COMPLETED");

        onboarding.action(OnboardingAction.ACTIVATE, Instant.parse("2026-08-23T12:00:00Z"));
        assertThat(OnboardingResponse.from(onboarding).allowedActions()).isEmpty();
    }

    @Test
    void attachingASecondEmployeeIsRejectedAsDuplicateCreation() {
        OnboardingCase onboarding = linkedCase();
        UUID employeeId = UUID.randomUUID();
        onboarding.attachEmployee(employeeId);
        onboarding.attachEmployee(employeeId);

        assertThatThrownBy(() -> onboarding.attachEmployee(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("onboarding employee is immutable");
    }

    private static OnboardingCase linkedCase() {
        OnboardingCase onboarding = new OnboardingCase(
                UUID.randomUUID(), UUID.randomUUID(), null,
                "Applicant", "متقدم", null);
        onboarding.assignOwner(UUID.randomUUID());
        return onboarding;
    }
}
