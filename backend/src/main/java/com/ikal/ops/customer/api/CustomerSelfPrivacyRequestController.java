package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CreateCustomerPrivacyRequestRequest;
import com.ikal.ops.customer.dto.CustomerPrivacyRequestResponse;
import com.ikal.ops.customer.service.CustomerPrivacyRequestService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/privacy-requests")
public class CustomerSelfPrivacyRequestController {
    private final CustomerPrivacyRequestService privacyRequestService;

    public CustomerSelfPrivacyRequestController(
            CustomerPrivacyRequestService privacyRequestService) {
        this.privacyRequestService = Objects.requireNonNull(
                privacyRequestService, "privacyRequestService is required");
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(operationId = "listOwnPrivacyRequests")
    public ApiResponse<List<CustomerPrivacyRequestResponse>> list(CurrentUser currentUser) {
        return ApiResponse.success(privacyRequestService.listOwn(currentUser));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    @Operation(operationId = "createCustomerPrivacyRequest")
    public ApiResponse<CustomerPrivacyRequestResponse> create(
            @Valid @RequestBody CreateCustomerPrivacyRequestRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(privacyRequestService.submitOwn(request, currentUser));
    }
}
