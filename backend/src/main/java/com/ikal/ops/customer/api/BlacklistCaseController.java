package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.customer.dto.BlacklistActionRequest;
import com.ikal.ops.customer.dto.BlacklistCaseResponse;
import com.ikal.ops.customer.dto.BlacklistWriteRequest;
import com.ikal.ops.customer.service.BlacklistCustomerIdentity;
import com.ikal.ops.customer.service.BlacklistManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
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
        List<BlacklistRecord> records = blacklist.search(user, customerId, scopeType, scopeId, status);
        Map<UUID, BlacklistCustomerIdentity> customerIdentities = blacklist.customerIdentities(
                records.stream().map(BlacklistRecord::getCustomerId).collect(Collectors.toSet()),
                user);
        Map<UUID, String> userEmails = blacklist.userEmails(actorIds(records), user);
        return ApiResponse.success(records.stream()
                .map(record -> response(record, customerIdentities, userEmails, now))
                .toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "createBlacklist")
    public ApiResponse<BlacklistCaseResponse> create(
            CurrentUser user, @Valid @RequestBody BlacklistWriteRequest request) {
        return ApiResponse.success(response(blacklist.create(request, user), user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "blacklistCase")
    public ApiResponse<BlacklistCaseResponse> get(CurrentUser user, @PathVariable UUID id) {
        return ApiResponse.success(response(blacklist.get(id, user), user));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "updateBlacklist")
    public ApiResponse<BlacklistCaseResponse> updateDraft(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistWriteRequest request) {
        return ApiResponse.success(response(blacklist.updateDraft(id, request, user), user));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "activateBlacklist")
    public ApiResponse<BlacklistCaseResponse> activate(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistActionRequest request) {
        return ApiResponse.success(response(blacklist.activate(id, request.reason(), user), user));
    }

    @PostMapping("/{id}/expire")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "expireBlacklist")
    public ApiResponse<BlacklistCaseResponse> expire(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistActionRequest request) {
        return ApiResponse.success(response(blacklist.expire(id, request.reason(), user), user));
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAnyAuthority('blacklist.manage','customer.manage')")
    @Operation(operationId = "restoreBlacklist")
    public ApiResponse<BlacklistCaseResponse> restore(
            CurrentUser user,
            @PathVariable UUID id,
            @Valid @RequestBody BlacklistActionRequest request) {
        return ApiResponse.success(response(blacklist.restore(id, request.reason(), user), user));
    }

    private BlacklistCaseResponse response(BlacklistRecord record, CurrentUser user) {
        Map<UUID, BlacklistCustomerIdentity> customerIdentities =
                blacklist.customerIdentities(List.of(record.getCustomerId()), user);
        Map<UUID, String> userEmails = blacklist.userEmails(actorIds(List.of(record)), user);
        return response(record, customerIdentities, userEmails, clock.instant());
    }

    private static BlacklistCaseResponse response(
            BlacklistRecord record,
            Map<UUID, BlacklistCustomerIdentity> customerIdentities,
            Map<UUID, String> userEmails,
            Instant now) {
        BlacklistCustomerIdentity customerIdentity = customerIdentities.get(record.getCustomerId());
        if (customerIdentity == null
                || customerIdentity.name() == null
                || customerIdentity.name().isBlank()) {
            throw new IllegalStateException("Blacklist case customer name is unavailable");
        }
        return BlacklistCaseResponse.from(
                record,
                customerIdentity.name(),
                customerIdentity.email(),
                record.getReviewerId() == null ? null : userEmails.get(record.getReviewerId()),
                userEmails.get(record.getCreatedBy()),
                now);
    }

    private static Set<UUID> actorIds(List<BlacklistRecord> records) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (BlacklistRecord record : records) {
            if (record.getReviewerId() != null) {
                ids.add(record.getReviewerId());
            }
            if (record.getCreatedBy() != null) {
                ids.add(record.getCreatedBy());
            }
        }
        return ids;
    }
}
