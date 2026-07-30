package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.service.CustomerOrderCancellationRequestService;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/orders")
public class CustomerOrderCancellationController {
    private final CustomerOrderCancellationRequestService cancellationService;

    public CustomerOrderCancellationController(
            CustomerOrderCancellationRequestService cancellationService) {
        this.cancellationService = Objects.requireNonNull(
                cancellationService, "cancellationService is required");
    }

    @PostMapping("/{id}/cancel-request")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<OrderTransitionResult> requestCancellation(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(cancellationService.requestCancellation(id, currentUser));
    }
}
