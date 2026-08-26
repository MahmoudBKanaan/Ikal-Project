package com.ikal.ops.dev.api;

import static com.ikal.ops.dev.dto.DevControlDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.dev.service.DevControlService;
import com.ikal.ops.notification.dto.NotificationManagementDtos.NotificationResponse;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dev")
@Profile({"dev", "local"})
@PreAuthorize("hasAuthority('system.dev.simulate')")
public class DevControlController {
    private final DevControlService service;
    public DevControlController(DevControlService service) { this.service = service; }

    @PostMapping("/reset")
    public ApiResponse<ResetResponse> resetDevEnvironment(
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.reset(key, user));
    }

    @GetMapping("/seed-manifest")
    public ApiResponse<SeedManifestResponse> getDevSeedManifest(CurrentUser user) {
        return ApiResponse.success(service.seedManifest(user));
    }

    @PostMapping("/messages/{id}/deliver")
    public ApiResponse<NotificationResponse> deliverDevMessage(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.deliverMessage(id, key, user));
    }

    @PostMapping("/messages/{id}/fail")
    public ApiResponse<NotificationResponse> failDevMessage(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody(required = false) MessageFailureRequest request, CurrentUser user) {
        return ApiResponse.success(service.failMessage(id, request, key, user));
    }

    @PostMapping("/outbox/run")
    public ApiResponse<OutboxRunResponse> runDevOutbox(
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.runOutbox(key, user));
    }

    @PostMapping("/time/advance")
    public ApiResponse<TimeAdvanceResponse> advanceDevTime(@Valid @RequestBody TimeAdvanceRequest request,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.advanceTime(request, key, user));
    }

    @PostMapping("/provider-faults")
    public ApiResponse<ProviderFaultResponse> configureDevProviderFault(
            @Valid @RequestBody ProviderFaultRequest request,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.configureFault(request, key, user));
    }

    @DeleteMapping("/provider-faults")
    public ApiResponse<ClearFaultsResponse> clearDevProviderFaults(
            @RequestParam(required = false) String provider,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.clearFaults(provider, key, user));
    }

    @PostMapping("/security-events")
    public ApiResponse<SecurityEventGenerationResponse> generateDevSecurityEvent(
            @Valid @RequestBody SecurityEventGenerationRequest request,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(service.generateSecurityEvent(request, key, user));
    }
}
