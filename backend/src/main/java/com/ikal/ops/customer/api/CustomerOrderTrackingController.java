package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerOrderTrackingResponse;
import com.ikal.ops.customer.service.CustomerOrderTrackingService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/orders")
public class CustomerOrderTrackingController {
    private final CustomerOrderTrackingService tracking;

    public CustomerOrderTrackingController(CustomerOrderTrackingService tracking) {
        this.tracking = Objects.requireNonNull(tracking, "tracking is required");
    }

    @GetMapping("/{id}/tracking")
    @PreAuthorize("isAuthenticated()")
    @Operation(operationId = "getCustomerOrderTracking")
    public ApiResponse<CustomerOrderTrackingResponse> getTracking(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(tracking.getTracking(id, currentUser));
    }
}
