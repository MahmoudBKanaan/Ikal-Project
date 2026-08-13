package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.CustomerPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordRegistrationRequest;
import com.ikal.ops.security.dto.EmailPasswordRegistrationResponse;
import com.ikal.ops.security.service.AuthService;
import com.ikal.ops.security.service.BrowserSessionService;
import com.ikal.ops.security.service.LoginEndpointRateLimits;
import com.ikal.ops.common.context.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final ClientIpResolver clientIpResolver;
    private final LoginEndpointRateLimits rateLimits;
    private final BrowserSessionService browserSessionService;

    public AuthController(
            AuthService authService,
            ClientIpResolver clientIpResolver,
            LoginEndpointRateLimits rateLimits,
            BrowserSessionService browserSessionService) {
        this.authService = Objects.requireNonNull(authService, "authService is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
        this.browserSessionService =
                Objects.requireNonNull(browserSessionService, "browserSessionService is required");
    }

    @PostMapping("/customer/login")
    public ResponseEntity<ApiResponse<CustomerLoginResponse>> customerLogin(
            @Valid @RequestBody CustomerPasswordLoginRequest request, HttpServletRequest servletRequest) {
        rateLimits.customerLogin(request.identifier(), clientIpResolver.resolve(servletRequest));
        CustomerLoginResponse login = authService.customerLogin(request);
        browserSessionService.establishAfterCustomerLogin(login, servletRequest);
        return ResponseEntity.ok(ApiResponse.success(login));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<EmailPasswordLoginResponse>> login(
            @Valid @RequestBody EmailPasswordLoginRequest request, HttpServletRequest servletRequest) {
        rateLimits.internalLogin(request.email(), clientIpResolver.resolve(servletRequest));
        EmailPasswordLoginResponse login = authService.login(request);
        browserSessionService.establishAfterLogin(login, servletRequest);
        return ResponseEntity.ok(ApiResponse.success(login));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<EmailPasswordRegistrationResponse>> register(
            @Valid @RequestBody EmailPasswordRegistrationRequest request) {
        return ResponseEntity.status(201).body(ApiResponse.success(authService.register(request)));
    }
}
