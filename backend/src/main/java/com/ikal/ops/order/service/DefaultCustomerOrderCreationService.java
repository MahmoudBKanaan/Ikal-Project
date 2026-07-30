package com.ikal.ops.order.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.CreateCustomerOrderCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resolves customer ownership from the authenticated user; supplied customer IDs are impossible. */
@Service
public class DefaultCustomerOrderCreationService implements CustomerOrderCreationService {
    private final CustomerRepository customerRepository;
    private final OrderCreationService orderCreationService;

    public DefaultCustomerOrderCreationService(
            CustomerRepository customerRepository,
            OrderCreationService orderCreationService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.orderCreationService = Objects.requireNonNull(
                orderCreationService, "orderCreationService is required");
    }

    @Override
    @Transactional
    public Order createOrder(CreateCustomerOrderCommand command) {
        Objects.requireNonNull(command, "command is required");
        CurrentUser user = command.pricingRequest().user();
        Customer customer = customerRepository
                .findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalStateException("Customer account is not active");
        }
        return orderCreationService.create(new CreatePricedOrderRequest(
                command.pricingRequest(), command.legalEntityId(), command.kitchenId(),
                customer.getId(), null));
    }
}
