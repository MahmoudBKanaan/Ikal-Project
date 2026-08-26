package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerPrivacyRequestResponse;
import com.ikal.ops.customer.dto.ResolvePrivacyRequestRequest;
import com.ikal.ops.customer.service.CustomerPrivacyRequestService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerManagementPrivacyRequestController {
    private final CustomerPrivacyRequestService privacyRequestService;

    public CustomerManagementPrivacyRequestController(
            CustomerPrivacyRequestService privacyRequestService) {
        this.privacyRequestService = Objects.requireNonNull(
                privacyRequestService, "privacyRequestService is required");
    }

    @GetMapping("/{id}/privacy-requests")
    @PreAuthorize("hasAuthority('customer.privacy.manage')")
    @Operation(operationId = "privacyRequests")
    public ApiResponse<List<CustomerPrivacyRequestResponse>> list(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(privacyRequestService.listForCustomer(id, currentUser));
    }

    @GetMapping("/{id}/privacy-requests/{requestId}")
    @PreAuthorize("hasAuthority('customer.privacy.manage')")
    @Operation(operationId = "getPrivacyRequest")
    public ApiResponse<CustomerPrivacyRequestResponse> get(
            @PathVariable UUID id, @PathVariable UUID requestId, CurrentUser currentUser) {
        return ApiResponse.success(privacyRequestService.getForCustomer(id, requestId, currentUser));
    }

    @PostMapping("/{id}/privacy-requests/{requestId}/resolve")
    @PreAuthorize("hasAuthority('customer.privacy.manage')")
    @Operation(operationId = "resolvePrivacyRequest")
    public ApiResponse<CustomerPrivacyRequestResponse> resolve(
            @PathVariable UUID id,
            @PathVariable UUID requestId,
            @Valid @RequestBody ResolvePrivacyRequestRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(
                privacyRequestService.resolve(id, requestId, request, currentUser));
    }
}
