package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.dto.GoogleOAuthAttachmentRequest;
import com.ikal.ops.security.dto.GoogleOAuthAttachmentResponse;
import com.ikal.ops.security.service.GoogleOAuthAttachmentService;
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
public class GoogleOAuthController {
    private final GoogleOAuthAttachmentService attachmentService;
    private final ClientIpResolver clientIpResolver;
    private final LoginEndpointRateLimits rateLimits;

    public GoogleOAuthController(
            GoogleOAuthAttachmentService attachmentService,
            ClientIpResolver clientIpResolver,
            LoginEndpointRateLimits rateLimits) {
        this.attachmentService = Objects.requireNonNull(attachmentService, "attachmentService is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
    }

    @PostMapping("/google")
    public ResponseEntity<ApiResponse<GoogleOAuthAttachmentResponse>> attachGoogle(
            @Valid @RequestBody GoogleOAuthAttachmentRequest request, HttpServletRequest servletRequest) {
        rateLimits.googleLogin(clientIpResolver.resolve(servletRequest));
        return ResponseEntity.ok(ApiResponse.success(attachmentService.attach(request.idToken())));
    }
}
