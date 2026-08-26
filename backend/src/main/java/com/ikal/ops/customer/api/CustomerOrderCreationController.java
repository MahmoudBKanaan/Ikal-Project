package com.ikal.ops.customer.api;

import com.ikal.ops.accounting.domain.InvoiceProblemCode;
import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CreateCustomerOrderRequest;
import com.ikal.ops.customer.dto.CustomerOrderCreatedResponse;
import com.ikal.ops.order.dto.CreateCustomerOrderCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.service.CustomerOrderCreationService;
import com.ikal.ops.order.service.CustomerOrderPricingContextFactory;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/orders")
public class CustomerOrderCreationController {
    private final CustomerOrderCreationService creationService;
    private final CustomerOrderPricingContextFactory pricingContexts;

    public CustomerOrderCreationController(CustomerOrderCreationService creationService,
            CustomerOrderPricingContextFactory pricingContexts) {
        this.creationService = Objects.requireNonNull(creationService, "creationService is required");
        this.pricingContexts = Objects.requireNonNull(pricingContexts, "pricingContexts is required");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerOrderCreatedResponse> create(
            CurrentUser currentUser, @Valid @RequestBody CreateCustomerOrderRequest request) {
        if (request.legalEntityId() != null) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_CLIENT_SUPPLIED);
        }
        OrderPricingRequest pricing = request.offerCode() == null
                ? pricingContexts.create(request.toOrderCommand(), currentUser)
                : pricingContexts.create(request.toOrderCommand(), currentUser, request.offerCode());
        return ApiResponse.success(CustomerOrderCreatedResponse.from(creationService.createOrder(
                new CreateCustomerOrderCommand(pricing, request.kitchenId(),
                        request.deliveryAddressId(), request.paymentMethod()))));
    }
}
