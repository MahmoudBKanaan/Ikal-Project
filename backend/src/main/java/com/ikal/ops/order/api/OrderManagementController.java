package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.service.ManagementOrderDetailService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderManagementController {
    private final ManagementOrderDetailService detailService;

    public OrderManagementController(ManagementOrderDetailService detailService) {
        this.detailService = Objects.requireNonNull(detailService, "detailService is required");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('orders.order.read')")
    public ApiResponse<ManagementOrderDetail> getOrder(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(detailService.getOrder(id, currentUser));
    }
}
