package com.ikal.ops.security.service;

import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.CustomerPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordRegistrationRequest;
import com.ikal.ops.security.dto.EmailPasswordRegistrationResponse;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Application facade for the SKB core authentication endpoints. */
@Service
public class AuthService {

    private final EmailPasswordLoginService internalLoginService;
    private final CustomerLoginService customerLoginService;
    private final EmailPasswordRegistrationService registrationService;

    public AuthService(
            EmailPasswordLoginService internalLoginService,
            CustomerLoginService customerLoginService,
            EmailPasswordRegistrationService registrationService) {
        this.internalLoginService = Objects.requireNonNull(internalLoginService, "internalLoginService is required");
        this.customerLoginService = Objects.requireNonNull(customerLoginService, "customerLoginService is required");
        this.registrationService = Objects.requireNonNull(registrationService, "registrationService is required");
    }

    public EmailPasswordLoginResponse login(EmailPasswordLoginRequest request) {
        return internalLoginService.login(Objects.requireNonNull(request, "request is required"));
    }

    public CustomerLoginResponse customerLogin(CustomerPasswordLoginRequest request) {
        return customerLoginService.login(Objects.requireNonNull(request, "request is required"));
    }

    public EmailPasswordRegistrationResponse register(EmailPasswordRegistrationRequest request) {
        return registrationService.register(Objects.requireNonNull(request, "request is required"));
    }
}
