package com.ikal.ops.loyalty.api;

import static com.ikal.ops.loyalty.dto.LoyaltyDtos.*;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.loyalty.service.LoyaltyManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class LoyaltyManagementController {
    private final LoyaltyManagementService service;
    public LoyaltyManagementController(LoyaltyManagementService service) {
        this.service = service;
    }

    @GetMapping("/loyalty/rules")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','loyalty.manage')")
    @Operation(operationId = "searchLoyaltyRules")
    public ApiResponse<List<RuleResponse>> rules(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type, CurrentUser user) {
        return ApiResponse.success(service.rules(status, type, user));
    }

    @PostMapping("/loyalty/rules") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "createLoyaltyRule")
    public ApiResponse<RuleResponse> createRule(@Valid @RequestBody RuleWriteRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.createRule(request, user));
    }

    @GetMapping("/loyalty/rules/{id}")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','loyalty.manage')")
    @Operation(operationId = "getLoyaltyRule")
    public ApiResponse<RuleResponse> rule(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(service.rule(id, user));
    }

    @PatchMapping("/loyalty/rules/{id}")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "updateLoyaltyRule")
    public ApiResponse<RuleResponse> updateRule(@PathVariable UUID id,
            @Valid @RequestBody RuleWriteRequest request, CurrentUser user) {
        return ApiResponse.success(service.updateRule(id, request, user));
    }

    @PostMapping("/loyalty/rules/{id}/activate")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "activateLoyaltyRule")
    public ApiResponse<RuleResponse> activateRule(@PathVariable UUID id,
            @Valid @RequestBody TransitionRequest request, CurrentUser user) {
        return ApiResponse.success(service.transitionRule(id, true, request, user));
    }

    @PostMapping("/loyalty/rules/{id}/deactivate")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "deactivateLoyaltyRule")
    public ApiResponse<RuleResponse> deactivateRule(@PathVariable UUID id,
            @Valid @RequestBody TransitionRequest request, CurrentUser user) {
        return ApiResponse.success(service.transitionRule(id, false, request, user));
    }

    @GetMapping("/loyalty/tiers")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','loyalty.manage')")
    @Operation(operationId = "listLoyaltyTiers")
    public ApiResponse<List<TierResponse>> tiers(CurrentUser user) {
        return ApiResponse.success(service.tiers(user));
    }

    @GetMapping("/loyalty/customers")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','loyalty.manage','wallet.adjust')")
    @Operation(operationId = "searchLoyaltyCustomers")
    public ApiResponse<List<LoyaltyCustomerOption>> customers(
            @RequestParam(required = false) String query, CurrentUser user) {
        return ApiResponse.success(service.searchCustomers(query, user));
    }

    @PostMapping("/loyalty/tiers") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "createLoyaltyTier")
    public ApiResponse<TierResponse> createTier(@Valid @RequestBody TierCreateRequest request,
            CurrentUser user) {
        return ApiResponse.success(service.createTier(request, user));
    }

    @PatchMapping("/loyalty/tiers/{id}")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "updateLoyaltyTier")
    public ApiResponse<TierResponse> updateTier(@PathVariable UUID id,
            @Valid @RequestBody TierWriteRequest request, CurrentUser user) {
        return ApiResponse.success(service.updateTier(id, request, user));
    }

    @GetMapping("/loyalty/accounts/{customerId}")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','loyalty.manage')")
    @Operation(operationId = "getManagementLoyaltyAccount")
    public ApiResponse<LoyaltyAccountResponse> loyaltyAccount(
            @PathVariable UUID customerId, CurrentUser user) {
        return ApiResponse.success(service.loyaltyAccount(customerId, user));
    }

    @PostMapping("/loyalty/accounts/{customerId}/adjustments")
    @PreAuthorize("hasAnyAuthority('loyalty.points.adjust','loyalty.manage')")
    @Operation(operationId = "adjustLoyaltyPoints")
    public ApiResponse<LoyaltyAccountResponse> adjustPoints(@PathVariable UUID customerId,
            @Valid @RequestBody PointsAdjustmentRequest request, CurrentUser user) {
        return ApiResponse.success(service.adjustPoints(customerId, request, user));
    }

    @PostMapping("/loyalty/accounts/{customerId}/earn")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "recordLoyaltyEarning")
    public ApiResponse<LoyaltyAccountResponse> earn(@PathVariable UUID customerId,
            @Valid @RequestBody PointsEventRequest request, CurrentUser user) {
        return ApiResponse.success(service.earn(customerId, request, user));
    }

    @PostMapping("/loyalty/accounts/{customerId}/redeem")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "recordLoyaltyRedemption")
    public ApiResponse<LoyaltyAccountResponse> redeem(@PathVariable UUID customerId,
            @Valid @RequestBody PointsEventRequest request, CurrentUser user) {
        return ApiResponse.success(service.redeem(customerId, request, user));
    }

    @PostMapping("/loyalty/accounts/{customerId}/refund")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "recordLoyaltyRefund")
    public ApiResponse<LoyaltyAccountResponse> refundPoints(@PathVariable UUID customerId,
            @Valid @RequestBody PointsEventRequest request, CurrentUser user) {
        return ApiResponse.success(service.refundPoints(customerId, request, user));
    }

    @PostMapping("/loyalty/expiry/run")
    @PreAuthorize("hasAuthority('loyalty.manage')")
    @Operation(operationId = "runLoyaltyExpiry")
    public ApiResponse<Integer> expire(@RequestParam Instant asOf, CurrentUser user) {
        return ApiResponse.success(service.expireDue(asOf, user));
    }

    @GetMapping("/wallet/accounts/{customerId}")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','wallet.adjust')")
    @Operation(operationId = "getManagementWalletAccount")
    public ApiResponse<WalletAccountResponse> walletAccount(
            @PathVariable UUID customerId, CurrentUser user) {
        return ApiResponse.success(service.walletAccount(customerId, user));
    }

    @PostMapping("/wallet/accounts/{customerId}/adjustments")
    @PreAuthorize("hasAuthority('wallet.adjust')")
    @Operation(operationId = "adjustWalletBalance")
    public ApiResponse<WalletAccountResponse> adjustWallet(@PathVariable UUID customerId,
            @Valid @RequestBody WalletAdjustmentRequest request, CurrentUser user) {
        return ApiResponse.success(service.adjustWallet(customerId, request, user));
    }

    @PostMapping("/wallet/accounts/{customerId}/refund")
    @PreAuthorize("hasAuthority('wallet.adjust')")
    @Operation(operationId = "recordWalletRefund")
    public ApiResponse<WalletAccountResponse> refundWallet(@PathVariable UUID customerId,
            @Valid @RequestBody WalletEventRequest request, CurrentUser user) {
        return ApiResponse.success(service.refundWallet(customerId, request, user));
    }

    @GetMapping("/loyalty/reconciliation/{customerId}")
    @PreAuthorize("hasAnyAuthority('loyalty.account.read','loyalty.manage','wallet.adjust')")
    @Operation(operationId = "reconcileLoyaltyWallet")
    public ApiResponse<ReconciliationResponse> reconcile(
            @PathVariable UUID customerId, CurrentUser user) {
        return ApiResponse.success(service.reconcile(customerId, user));
    }
}
