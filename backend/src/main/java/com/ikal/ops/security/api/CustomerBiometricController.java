package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.dto.BiometricChallengeRequest;
import com.ikal.ops.security.dto.BiometricChallengeResponse;
import com.ikal.ops.security.dto.BiometricDeviceStatusResponse;
import com.ikal.ops.security.dto.BiometricLoginRequest;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.EnrollBiometricDeviceRequest;
import com.ikal.ops.security.service.BrowserSessionService;
import com.ikal.ops.security.service.CustomerBiometricDeviceService;
import com.ikal.ops.security.service.CustomerBiometricLoginService;
import com.ikal.ops.security.service.LoginEndpointRateLimits;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/biometric")
public class CustomerBiometricController {

    private final CustomerBiometricDeviceService deviceService;
    private final CustomerBiometricLoginService loginService;
    private final LoginEndpointRateLimits rateLimits;
    private final ClientIpResolver clientIpResolver;
    private final BrowserSessionService browserSessionService;

    public CustomerBiometricController(
            CustomerBiometricDeviceService deviceService,
            CustomerBiometricLoginService loginService,
            LoginEndpointRateLimits rateLimits,
            ClientIpResolver clientIpResolver,
            BrowserSessionService browserSessionService) {
        this.deviceService = Objects.requireNonNull(deviceService, "deviceService is required");
        this.loginService = Objects.requireNonNull(loginService, "loginService is required");
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.browserSessionService =
                Objects.requireNonNull(browserSessionService, "browserSessionService is required");
    }

    @GetMapping
    public ApiResponse<BiometricDeviceStatusResponse> status(
            @RequestParam UUID deviceId, CurrentUser currentUser) {
        return ApiResponse.success(deviceService.status(currentUser, deviceId));
    }

    @PostMapping("/enroll")
    public ApiResponse<BiometricDeviceStatusResponse> enroll(
            @Valid @RequestBody EnrollBiometricDeviceRequest request, CurrentUser currentUser) {
        return ApiResponse.success(deviceService.enroll(currentUser, request));
    }

    @DeleteMapping
    public ApiResponse<BiometricDeviceStatusResponse> disable(
            @RequestParam UUID deviceId, CurrentUser currentUser) {
        return ApiResponse.success(deviceService.disable(currentUser, deviceId));
    }

    @PostMapping("/challenge")
    public ResponseEntity<ApiResponse<BiometricChallengeResponse>> challenge(
            @Valid @RequestBody BiometricChallengeRequest request, HttpServletRequest servletRequest) {
        rateLimits.biometricLogin(request.deviceId().toString(), clientIpResolver.resolve(servletRequest));
        return ResponseEntity.ok(ApiResponse.success(loginService.challenge(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<CustomerLoginResponse>> login(
            @Valid @RequestBody BiometricLoginRequest request, HttpServletRequest servletRequest) {
        rateLimits.biometricLogin(request.deviceId().toString(), clientIpResolver.resolve(servletRequest));
        CustomerLoginResponse login = loginService.login(request);
        browserSessionService.establishAfterCustomerLogin(login, servletRequest);
        return ResponseEntity.ok(ApiResponse.success(login));
    }
}
