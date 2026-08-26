package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderOutForDeliveryService;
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
public class OrderOutForDeliveryController {
    private final OrderOutForDeliveryService service;

    public OrderOutForDeliveryController(OrderOutForDeliveryService service) {
        this.service = Objects.requireNonNull(service, "service is required");
    }

    @PostMapping("/{id}/out-for-delivery")
    @PreAuthorize("hasAuthority('orders.order.manage')")
    public ApiResponse<OrderTransitionResult> markOutForDelivery(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(service.markOutForDelivery(id, currentUser));
    }
}
