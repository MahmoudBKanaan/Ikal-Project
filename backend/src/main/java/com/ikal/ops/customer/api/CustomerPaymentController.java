package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerPaymentResponse;
import com.ikal.ops.customer.service.CustomerPaymentQueryService;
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
public class CustomerPaymentController {
    private final CustomerPaymentQueryService paymentQueryService;

    public CustomerPaymentController(CustomerPaymentQueryService paymentQueryService) {
        this.paymentQueryService = Objects.requireNonNull(paymentQueryService);
    }

    @GetMapping("/{id}/payment")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerPaymentResponse> getPayment(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(paymentQueryService.getLatestPayment(id, currentUser));
    }
}
