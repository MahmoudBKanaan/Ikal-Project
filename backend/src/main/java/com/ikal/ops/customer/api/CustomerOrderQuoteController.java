package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.CreateCustomerOrderRequest;
import com.ikal.ops.customer.dto.CustomerOrderQuoteResponse;
import com.ikal.ops.customer.service.CustomerOrderQuoteAddressValidationService;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.service.CustomerOrderPricingContextFactory;
import com.ikal.ops.order.service.OrderPricingEngine;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/quotes")
public class CustomerOrderQuoteController {
    private final CustomerOrderPricingContextFactory pricingContexts;
    private final OrderPricingEngine pricingEngine;
    private final CustomerOrderQuoteAddressValidationService addressValidation;
    private final int deliveryEstimateMinutes;
    private final int pickupEstimateMinutes;

    public CustomerOrderQuoteController(
            CustomerOrderPricingContextFactory pricingContexts,
            OrderPricingEngine pricingEngine,
            CustomerOrderQuoteAddressValidationService addressValidation,
            @Value("${ikal.orders.delivery-estimate-minutes:15}") int deliveryEstimateMinutes,
            @Value("${ikal.orders.pickup-estimate-minutes:10}") int pickupEstimateMinutes) {
        this.pricingContexts = Objects.requireNonNull(pricingContexts);
        this.pricingEngine = Objects.requireNonNull(pricingEngine);
        this.addressValidation = Objects.requireNonNull(addressValidation);
        this.deliveryEstimateMinutes = requirePositive(
                deliveryEstimateMinutes, "deliveryEstimateMinutes");
        this.pickupEstimateMinutes = requirePositive(
                pickupEstimateMinutes, "pickupEstimateMinutes");
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerOrderQuoteResponse> quote(
            CurrentUser currentUser, @Valid @RequestBody CreateCustomerOrderRequest request) {
        addressValidation.validate(request, currentUser);
        OrderPricingRequest pricing = request.offerCode() == null
                ? pricingContexts.create(request.toOrderCommand(), currentUser)
                : pricingContexts.create(request.toOrderCommand(), currentUser, request.offerCode());
        int estimate = request.orderType() == OrderType.DELIVERY
                ? deliveryEstimateMinutes : pickupEstimateMinutes;
        return ApiResponse.success(CustomerOrderQuoteResponse.from(
                pricingEngine.price(pricing), request, estimate, List.of(PaymentMethod.CASH),
                pricing.taxRule().rate()));
    }

    private static int requirePositive(int value, String field) {
        if (value < 1) throw new IllegalArgumentException(field + " must be positive");
        return value;
    }
}
