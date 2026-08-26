package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.OrderCancelRequest;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderCancellationService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderCancellationController {
    private final OrderCancellationService cancellationService;

    public OrderCancellationController(OrderCancellationService cancellationService) {
        this.cancellationService = Objects.requireNonNull(
                cancellationService, "cancellationService is required");
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('orders.order.cancel')")
    public ApiResponse<OrderTransitionResult> cancel(
            @PathVariable UUID id,
            @Valid @RequestBody OrderCancelRequest request,
            CurrentUser currentUser) {
        return ApiResponse.success(
                cancellationService.cancelOrder(id, currentUser, request.reason()));
    }
}
