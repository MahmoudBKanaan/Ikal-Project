package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.service.AccountDisableService;
import java.util.Set;
import java.util.UUID;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountStatusControllerTest {

    @Mock private AccountDisableService accountDisableService;
    @InjectMocks private AccountStatusController controller;

    @Test
    void delegatesDisableToAuditedProductionService() {
        UUID userId = UUID.randomUUID();
        DisableUserResponse expected = new DisableUserResponse(userId, UserStatus.DISABLED, 3);
        when(accountDisableService.disableUser(userId, "Employment ended")).thenReturn(expected);

        CurrentUser actor = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "admin", Set.of("security.user.manage"), Set.of());
        var response = controller.disable(userId, actor, new DisableUserRequest("Employment ended"));

        assertThat(response.data()).isEqualTo(expected);
        verify(accountDisableService).disableUser(userId, "Employment ended");
    }

    @Test
    void propagatesDisableFailureFromProductionService() {
        UUID userId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "admin", Set.of("security.user.manage"), Set.of());
        IllegalStateException failure = new IllegalStateException("disable failed");
        when(accountDisableService.disableUser(userId, "Policy violation")).thenThrow(failure);

        assertThatThrownBy(() -> controller.disable(
                        userId, actor, new DisableUserRequest("Policy violation")))
                .isSameAs(failure);

    }

    @Test
    void requiresNonBlankBoundedReason() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            Set<ConstraintViolation<DisableUserRequest>> blank =
                    validator.validate(new DisableUserRequest(" "));
            Set<ConstraintViolation<DisableUserRequest>> tooLong =
                    validator.validate(new DisableUserRequest("x".repeat(256)));

            assertThat(blank).isNotEmpty();
            assertThat(tooLong).isNotEmpty();
        }
    }
}
