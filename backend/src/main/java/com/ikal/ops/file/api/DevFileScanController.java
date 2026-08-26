package com.ikal.ops.file.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.file.dto.DevFileScanResultRequest;
import com.ikal.ops.file.dto.FileScanStatusResponse;
import com.ikal.ops.file.service.FileLifecycleService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile({"dev", "local"})
@RequestMapping("/api/v1/dev/files")
@PreAuthorize("hasAuthority('file.manage')")
public class DevFileScanController {
    private final FileLifecycleService lifecycle;

    public DevFileScanController(FileLifecycleService lifecycle) {
        this.lifecycle = lifecycle;
    }

    @PostMapping("/{id}/scan-result")
    @Operation(operationId = "setDevFileScanResult")
    public ApiResponse<FileScanStatusResponse> setDevFileScanResult(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody DevFileScanResultRequest request) {
        return ApiResponse.success(lifecycle.setDevScanResult(id, request, idempotencyKey, currentUser));
    }
}
