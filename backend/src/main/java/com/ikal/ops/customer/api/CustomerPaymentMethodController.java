package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CustomerPaymentMethodResponse;
import com.ikal.ops.customer.service.CustomerPaymentMethodService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/payment-methods")
public class CustomerPaymentMethodController {
    private final CustomerPaymentMethodService paymentMethodService;

    public CustomerPaymentMethodController(CustomerPaymentMethodService paymentMethodService) {
        this.paymentMethodService = Objects.requireNonNull(paymentMethodService);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<CustomerPaymentMethodResponse>> list(CurrentUser currentUser) {
        return ApiResponse.success(paymentMethodService.list(currentUser).stream()
                .map(CustomerPaymentMethodResponse::from).toList());
    }

    @PutMapping("/{id}/default")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerPaymentMethodResponse> makeDefault(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(CustomerPaymentMethodResponse.from(
                paymentMethodService.makeDefault(id, currentUser)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void delete(@PathVariable UUID id, CurrentUser currentUser) {
        paymentMethodService.delete(id, currentUser);
    }
}
