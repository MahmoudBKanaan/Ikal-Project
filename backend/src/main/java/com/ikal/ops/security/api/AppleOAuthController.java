package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.dto.AppleOAuthAttachmentRequest;
import com.ikal.ops.security.dto.AppleOAuthAttachmentResponse;
import com.ikal.ops.security.service.AppleOAuthAttachmentService;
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
@RequestMapping("/api/v1/auth/oauth")
public class AppleOAuthController {
    private final AppleOAuthAttachmentService attachmentService;
    private final ClientIpResolver clientIpResolver;
    private final LoginEndpointRateLimits rateLimits;

    public AppleOAuthController(
            AppleOAuthAttachmentService attachmentService,
            ClientIpResolver clientIpResolver,
            LoginEndpointRateLimits rateLimits) {
        this.attachmentService = Objects.requireNonNull(attachmentService, "attachmentService is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
    }

    @PostMapping("/apple")
    public ResponseEntity<ApiResponse<AppleOAuthAttachmentResponse>> attachApple(
            @Valid @RequestBody AppleOAuthAttachmentRequest request, HttpServletRequest servletRequest) {
        rateLimits.appleLogin(clientIpResolver.resolve(servletRequest));
        return ResponseEntity.ok(ApiResponse.success(
                attachmentService.attach(request.idToken(), request.nonce())));
    }
}
