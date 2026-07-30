package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderKitchenDispatchService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderKitchenDispatchController {
    private final OrderKitchenDispatchService dispatchService;

    public OrderKitchenDispatchController(OrderKitchenDispatchService dispatchService) {
        this.dispatchService = Objects.requireNonNull(dispatchService, "dispatchService is required");
    }

    @PostMapping("/{id}/send-to-kitchen")
    @PreAuthorize("hasAuthority('orders.order.manage')")
    public ApiResponse<OrderTransitionResult> sendToKitchen(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(dispatchService.sendToKitchen(id, currentUser));
    }
}
