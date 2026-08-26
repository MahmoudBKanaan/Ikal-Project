package com.ikal.ops.integration.api;

import static com.ikal.ops.integration.dto.IntegrationManagementDtos.*;

import com.ikal.ops.common.api.*;
import com.ikal.ops.integration.service.IntegrationManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/integrations")
public class IntegrationManagementController {
    private static final String READ_ACCESS =
            "hasAnyAuthority('integration.read','integration.manage','platform_order.manage')";
    private static final String MANAGE_ACCESS =
            "hasAnyAuthority('integration.manage','platform_order.manage')";
    private final IntegrationManagementService integrations;

    public IntegrationManagementController(IntegrationManagementService integrations) {
        this.integrations = integrations;
    }

    @GetMapping("/providers")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "searchIntegrationProviders")
    public ApiResponse<PageResponse<ProviderResponse>> searchIntegrationProviders(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, CurrentUser user) {
        return ApiResponse.success(integrations.providers(PaginationRequest.of(page, size), user));
    }

    @GetMapping("/accounts")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "searchIntegrationAccounts")
    public ApiResponse<PageResponse<AccountResponse>> searchIntegrationAccounts(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, CurrentUser user) {
        return ApiResponse.success(integrations.accounts(PaginationRequest.of(page, size), user));
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(MANAGE_ACCESS)
    @Operation(operationId = "createIntegrationAccount")
    public ApiResponse<AccountResponse> createIntegrationAccount(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateAccountRequest request, CurrentUser user) {
        return ApiResponse.success(integrations.createAccount(request, key, user));
    }

    @PatchMapping("/accounts/{id}")
    @PreAuthorize(MANAGE_ACCESS)
    @Operation(operationId = "updateIntegrationAccount")
    public ApiResponse<AccountResponse> updateIntegrationAccount(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody UpdateAccountRequest request, CurrentUser user) {
        return ApiResponse.success(integrations.updateAccount(id, request, key, user));
    }

    @GetMapping("/health")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "getIntegrationProviderHealth")
    public ApiResponse<IntegrationHealthResponse> getIntegrationProviderHealth(CurrentUser user) {
        return ApiResponse.success(integrations.health(user));
    }

    @GetMapping("/outbox")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "searchIntegrationOutbox")
    public ApiResponse<PageResponse<OutboxSummaryResponse>> searchIntegrationOutbox(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, CurrentUser user) {
        return ApiResponse.success(integrations.outbox(PaginationRequest.of(page, size), user));
    }

    @GetMapping("/outbox/{id}")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "getIntegrationOutboxEvent")
    public ApiResponse<OutboxDetailResponse> getIntegrationOutboxEvent(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(integrations.outboxDetail(id, user));
    }

    @PostMapping("/outbox/{id}/retry")
    @PreAuthorize(MANAGE_ACCESS)
    @Operation(operationId = "retryIntegrationOutboxEvent")
    public ApiResponse<OutboxSummaryResponse> retryIntegrationOutboxEvent(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key, CurrentUser user) {
        return ApiResponse.success(integrations.retryOutbox(id, key, user));
    }

    @PostMapping("/outbox/{id}/dead-letter")
    @PreAuthorize(MANAGE_ACCESS)
    @Operation(operationId = "deadLetterIntegrationOutboxEvent")
    public ApiResponse<OutboxSummaryResponse> deadLetterIntegrationOutboxEvent(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody DeadLetterRequest request, CurrentUser user) {
        return ApiResponse.success(integrations.deadLetterOutbox(id, request, key, user));
    }

    @GetMapping("/inbox")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "searchIntegrationInbox")
    public ApiResponse<PageResponse<InboxSummaryResponse>> searchIntegrationInbox(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, CurrentUser user) {
        return ApiResponse.success(integrations.inbox(PaginationRequest.of(page, size), user));
    }

    @GetMapping("/inbox/{id}")
    @PreAuthorize(READ_ACCESS)
    @Operation(operationId = "getIntegrationInboxEvent")
    public ApiResponse<InboxDetailResponse> getIntegrationInboxEvent(
            @PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(integrations.inboxDetail(id, user));
    }
}
