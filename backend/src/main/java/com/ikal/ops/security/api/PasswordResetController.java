package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.security.dto.PasswordResetRequest;
import com.ikal.ops.security.dto.PasswordResetConfirmRequest;
import com.ikal.ops.security.dto.PasswordResetConfirmResponse;
import com.ikal.ops.security.dto.PasswordResetRequestResponse;
import com.ikal.ops.security.service.PasswordResetRequestService;
import com.ikal.ops.security.service.PasswordResetConfirmService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/password-reset")
public class PasswordResetController {
    private final PasswordResetRequestService requestService;
    private final ClientIpResolver clientIpResolver;
    private final PasswordResetConfirmService confirmService;

    public PasswordResetController(
            PasswordResetRequestService requestService,
            ClientIpResolver clientIpResolver,
            PasswordResetConfirmService confirmService) {
        this.requestService = Objects.requireNonNull(requestService, "requestService is required");
        this.clientIpResolver = Objects.requireNonNull(clientIpResolver, "clientIpResolver is required");
        this.confirmService = Objects.requireNonNull(confirmService, "confirmService is required");
    }

    @PostMapping("/request")
    public ResponseEntity<ApiResponse<PasswordResetRequestResponse>> request(
            @Valid @RequestBody PasswordResetRequest body, HttpServletRequest request) {
        return ResponseEntity.accepted().body(ApiResponse.success(
                requestService.request(body.email(), clientIpResolver.resolve(request))));
    }

    @PostMapping("/confirm")
    public ResponseEntity<ApiResponse<PasswordResetConfirmResponse>> confirm(
            @Valid @RequestBody PasswordResetConfirmRequest body) {
        return ResponseEntity.ok(ApiResponse.success(
                confirmService.confirm(body.email(), body.token(), body.newPassword())));
    }
}
