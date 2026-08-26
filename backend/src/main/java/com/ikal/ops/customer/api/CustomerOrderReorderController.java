package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerReorderQuoteResponse;
import com.ikal.ops.customer.service.CustomerOrderReorderService;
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
public class CustomerOrderReorderController {
    private final CustomerOrderReorderService reorderService;

    public CustomerOrderReorderController(CustomerOrderReorderService reorderService) {
        this.reorderService = Objects.requireNonNull(reorderService);
    }

    @PostMapping("/{id}/reorder-quote")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerReorderQuoteResponse> quote(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(reorderService.quote(id, currentUser));
    }
}
