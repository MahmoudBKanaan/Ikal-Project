package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.dto.RefreshTokenRotationRequest;
import com.ikal.ops.security.dto.RefreshTokenRotationResponse;
import com.ikal.ops.security.service.RefreshTokenRotationService;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class RefreshTokenController {
    private final RefreshTokenRotationService rotationService;

    public RefreshTokenController(RefreshTokenRotationService rotationService) {
        this.rotationService = Objects.requireNonNull(rotationService, "rotationService is required");
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<RefreshTokenRotationResponse>> refresh(
            @Valid @RequestBody RefreshTokenRotationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(rotationService.rotate(request.refreshToken())));
    }
}
