package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CreateCustomerOrderRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.service.DeliveryServiceabilityService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Resolves the authenticated customer and validates delivery serviceability for quotes. */
@Service
public class CustomerOrderQuoteAddressValidationService {
    private final CustomerRepository customers;
    private final DeliveryServiceabilityService serviceability;

    public CustomerOrderQuoteAddressValidationService(
            CustomerRepository customers, DeliveryServiceabilityService serviceability) {
        this.customers = Objects.requireNonNull(customers, "customers is required");
        this.serviceability = Objects.requireNonNull(serviceability, "serviceability is required");
    }

    public void validate(CreateCustomerOrderRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(user, "user is required");
        if (request.orderType() != OrderType.DELIVERY) {
            if (request.deliveryAddressId() != null) {
                throw new IllegalArgumentException(
                        "deliveryAddressId is allowed only for delivery orders");
            }
            return;
        }
        if (request.deliveryAddressId() == null) {
            throw new IllegalArgumentException("deliveryAddressId is required for delivery orders");
        }
        if (request.outletId() == null) {
            throw new IllegalArgumentException("outletId is required for delivery orders");
        }
        Customer customer = customers.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        serviceability.requireDeliverable(
                customer.getId(), request.outletId(), request.deliveryAddressId());
    }
}
