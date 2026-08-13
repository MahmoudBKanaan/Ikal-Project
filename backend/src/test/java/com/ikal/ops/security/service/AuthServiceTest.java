package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.CustomerPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordRegistrationRequest;
import com.ikal.ops.security.dto.EmailPasswordRegistrationResponse;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private EmailPasswordLoginService internalLoginService;
    @Mock private CustomerLoginService customerLoginService;
    @Mock private EmailPasswordRegistrationService registrationService;
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(internalLoginService, customerLoginService, registrationService);
    }

    @Test
    void delegatesInternalLoginWithoutTransformingSafeResult() {
        EmailPasswordLoginRequest request =
                new EmailPasswordLoginRequest("admin@ikal.sa", "secure password");
        EmailPasswordLoginResponse expected = new EmailPasswordLoginResponse(
                UUID.randomUUID(), UUID.randomUUID(), UserType.INTERNAL, true, false);
        when(internalLoginService.login(request)).thenReturn(expected);

        assertThat(service.login(request)).isSameAs(expected);
        verify(internalLoginService).login(request);
    }

    @Test
    void delegatesCustomerLoginToCustomerOnlyFlow() {
        CustomerPasswordLoginRequest request =
                new CustomerPasswordLoginRequest("customer@example.com", "secure password");
        CustomerLoginResponse expected = new CustomerLoginResponse(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), false);
        when(customerLoginService.login(request)).thenReturn(expected);

        assertThat(service.customerLogin(request)).isSameAs(expected);
        verify(customerLoginService).login(request);
    }

    @Test
    void delegatesRegistrationWithoutAcceptingPrivilegeContext() {
        EmailPasswordRegistrationRequest request = new EmailPasswordRegistrationRequest(
                "customer@example.com", "secure password", "Customer", "+966500000000");
        EmailPasswordRegistrationResponse expected = new EmailPasswordRegistrationResponse(
                UUID.randomUUID(), UUID.randomUUID(), UserType.CUSTOMER,
                CustomerStatus.PENDING_VERIFICATION, true);
        when(registrationService.register(request)).thenReturn(expected);

        assertThat(service.register(request)).isSameAs(expected);
        verify(registrationService).register(request);
    }

    @Test
    void rejectsNullRequestsAtFacadeBoundary() {
        assertThatThrownBy(() -> service.login(null))
                .isInstanceOf(NullPointerException.class).hasMessage("request is required");
        assertThatThrownBy(() -> service.customerLogin(null))
                .isInstanceOf(NullPointerException.class).hasMessage("request is required");
        assertThatThrownBy(() -> service.register(null))
                .isInstanceOf(NullPointerException.class).hasMessage("request is required");
    }

    @Test
    void propagatesSafeInternalLoginFailureWithoutTryingAnotherAuthenticationFlow() {
        EmailPasswordLoginRequest request =
                new EmailPasswordLoginRequest("missing@example.com", "wrong password");
        BadCredentialsException failure = new BadCredentialsException("Authentication failed");
        when(internalLoginService.login(request)).thenThrow(failure);

        assertThatThrownBy(() -> service.login(request)).isSameAs(failure);

        verify(internalLoginService).login(request);
        verifyNoInteractions(customerLoginService, registrationService);
    }

    @Test
    void propagatesCustomerLoginFailureWithoutFallingBackToInternalLogin() {
        CustomerPasswordLoginRequest request =
                new CustomerPasswordLoginRequest("customer@example.com", "wrong password");
        BadCredentialsException failure = new BadCredentialsException("Authentication failed");
        when(customerLoginService.login(request)).thenThrow(failure);

        assertThatThrownBy(() -> service.customerLogin(request)).isSameAs(failure);

        verify(customerLoginService).login(request);
        verifyNoInteractions(internalLoginService, registrationService);
    }

    @Test
    void requiresEverySpecializedSecurityService() {
        assertThatThrownBy(() -> new AuthService(null, customerLoginService, registrationService))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("internalLoginService is required");
        assertThatThrownBy(() -> new AuthService(internalLoginService, null, registrationService))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("customerLoginService is required");
        assertThatThrownBy(() -> new AuthService(internalLoginService, customerLoginService, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("registrationService is required");
    }
}
