package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.hr.domain.OnboardingCase;
import com.ikal.ops.hr.repository.OnboardingCaseRepository;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import com.ikal.ops.recruitment.service.JobApplicationStatusChangeService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OnboardingApplicationAcceptanceServiceTest {
    @Mock private OnboardingCaseRepository onboardings;
    @Mock private JobApplicationStatusChangeService applications;
    @Mock private PermissionService permissions;

    @Test
    void acceptanceRetryDoesNotRepeatTheRecruitmentTransition() throws Exception {
        CurrentUser actor = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("hr.employee.manage", "recruitment.application.manage"), Set.of());
        UUID applicationId = UUID.randomUUID();
        OnboardingCase onboarding = new OnboardingCase(
                actor.ikalCompanyId(), applicationId, null, "Applicant", "متقدم", null);
        setId(onboarding);
        when(onboardings.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                onboarding.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(onboarding));
        when(onboardings.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var first = service().accept(onboarding.getId(), "en", actor);
        var retry = service().accept(onboarding.getId(), "en", actor);

        assertThat(first.applicationAccepted()).isTrue();
        assertThat(retry.applicationAccepted()).isTrue();
        verify(applications, times(1)).change(
                applicationId, JobApplicationStatus.ACCEPTED, "en", actor);
    }

    private OnboardingApplicationAcceptanceService service() {
        return new OnboardingApplicationAcceptanceService(onboardings, applications, permissions);
    }

    private static void setId(OnboardingCase onboarding) throws Exception {
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(onboarding, UUID.randomUUID());
    }
}
