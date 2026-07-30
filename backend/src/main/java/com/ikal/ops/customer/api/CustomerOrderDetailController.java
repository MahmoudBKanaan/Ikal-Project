package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse;
import com.ikal.ops.customer.service.CustomerOrderDetailService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/orders")
public class CustomerOrderDetailController {
    private final CustomerOrderDetailService detailService;

    public CustomerOrderDetailController(CustomerOrderDetailService detailService) {
        this.detailService = Objects.requireNonNull(detailService, "detailService is required");
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerOrderDetailResponse> getOrder(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(detailService.getOrder(id, currentUser));
    }
}
