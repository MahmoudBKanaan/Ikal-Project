package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.SaudiMobileLoginChallengeResponse;
import com.ikal.ops.security.dto.SaudiMobileLoginRequest;
import com.ikal.ops.security.dto.SaudiMobileLoginVerifyRequest;
import com.ikal.ops.security.service.WhatsAppOtpLoginService;
import com.ikal.ops.security.service.OtpEndpointRateLimits;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/otp/whatsapp")
public class WhatsAppOtpController {
    private final WhatsAppOtpLoginService loginService;
    private final ClientIpResolver clientIpResolver;
    private final OtpEndpointRateLimits rateLimits;

    public WhatsAppOtpController(
            WhatsAppOtpLoginService loginService,
            ClientIpResolver clientIpResolver,
            OtpEndpointRateLimits rateLimits) {
        this.loginService = Objects.requireNonNull(loginService, "loginService is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
    }

    @PostMapping("/request")
    public ResponseEntity<ApiResponse<SaudiMobileLoginChallengeResponse>> request(
            @Valid @RequestBody SaudiMobileLoginRequest body, HttpServletRequest request) {
        String clientIp = clientIpResolver.resolve(request);
        rateLimits.whatsAppRequest(body.phone(), clientIp);
        return ResponseEntity.ok(ApiResponse.success(
                loginService.request(body.phone(), clientIp)));
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<CustomerLoginResponse>> verify(
            @Valid @RequestBody SaudiMobileLoginVerifyRequest body, HttpServletRequest request) {
        rateLimits.whatsAppVerify(body.verificationId(), clientIpResolver.resolve(request));
        return ResponseEntity.ok(ApiResponse.success(
                loginService.verify(body.verificationId(), body.otp())));
    }
}
