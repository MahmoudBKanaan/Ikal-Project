package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderPreparingService;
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
public class OrderPreparingController {
    private final OrderPreparingService preparingService;

    public OrderPreparingController(OrderPreparingService preparingService) {
        this.preparingService = Objects.requireNonNull(
                preparingService, "preparingService is required");
    }

    @PostMapping("/{id}/preparing")
    @PreAuthorize("hasAuthority('orders.order.manage')")
    public ApiResponse<OrderTransitionResult> markPreparing(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(preparingService.markPreparing(id, currentUser));
    }
}
