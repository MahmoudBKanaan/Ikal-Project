package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderCompletionService;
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
public class OrderCompletionController {
    private final OrderCompletionService completionService;

    public OrderCompletionController(OrderCompletionService completionService) {
        this.completionService = Objects.requireNonNull(
                completionService, "completionService is required");
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('orders.order.complete')")
    public ApiResponse<OrderTransitionResult> complete(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(completionService.completeOrder(id, currentUser));
    }
}
