package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.dto.BlacklistActionRequest;
import com.ikal.ops.customer.dto.BlacklistCaseResponse;
import com.ikal.ops.customer.dto.BlacklistWriteRequest;
import com.ikal.ops.customer.service.BlacklistManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blacklist-cases")
public class BlacklistCaseController {
    private final BlacklistManagementService blacklist;
    private final Clock clock;

    @Autowired
    public BlacklistCaseController(BlacklistManagementService blacklist) {
        this(blacklist, Clock.systemUTC());
    }

    BlacklistCaseController(BlacklistManagementService blacklist, Clock clock) {
        this.blacklist = Objects.requireNonNull(blacklist, "blacklist is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "blacklistCases")
    public ApiResponse<List<BlacklistCaseResponse>> search(
            CurrentUser user,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) ScopeType scopeType,
            @RequestParam(required = false) UUID scopeId,
            @RequestParam(required = false) BlacklistStatus status) {
        Instant now = clock.instant();
        return ApiResponse.success(blacklist.search(user, customerId, scopeType, scopeId, status)
                .stream()
                .map(record -> BlacklistCaseResponse.from(record, now))
                .toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "createBlacklist")
    public ApiResponse<BlacklistCaseResponse> create(
            CurrentUser user, @Valid @RequestBody BlacklistWriteRequest request) {
        return ApiResponse.success(BlacklistCaseResponse.from(
                blacklist.create(request, user), clock.instant()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "blacklistCase")
    public ApiResponse<BlacklistCaseResponse> get(CurrentUser user, @PathVariable UUID id) {
        return ApiResponse.success(BlacklistCaseResponse.from(
                blacklist.get(id, user), clock.instant()));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "updateBlacklist")
    public ApiResponse<BlacklistCaseResponse> updateDraft(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistWriteRequest request) {
        return ApiResponse.success(BlacklistCaseResponse.from(
                blacklist.updateDraft(id, request, user), clock.instant()));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "activateBlacklist")
    public ApiResponse<BlacklistCaseResponse> activate(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistActionRequest request) {
        return ApiResponse.success(BlacklistCaseResponse.from(
                blacklist.activate(id, request.reason(), user), clock.instant()));
    }

    @PostMapping("/{id}/expire")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "expireBlacklist")
    public ApiResponse<BlacklistCaseResponse> expire(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistActionRequest request) {
        return ApiResponse.success(BlacklistCaseResponse.from(
                blacklist.expire(id, request.reason(), user), clock.instant()));
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "restoreBlacklist")
    public ApiResponse<BlacklistCaseResponse> restore(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistActionRequest request) {
        return ApiResponse.success(BlacklistCaseResponse.from(
                blacklist.restore(id, request.reason(), user), clock.instant()));
    }
}
