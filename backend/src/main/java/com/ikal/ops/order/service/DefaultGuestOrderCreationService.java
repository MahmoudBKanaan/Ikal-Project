package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.CreateGuestOrderCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Delegates guest checkout to the same authoritative transactional order creator. */
@Service
public class DefaultGuestOrderCreationService implements GuestOrderCreationService {
    private final OrderCreationService orderCreationService;

    public DefaultGuestOrderCreationService(OrderCreationService orderCreationService) {
        this.orderCreationService = Objects.requireNonNull(
                orderCreationService, "orderCreationService is required");
    }

    @Override
    public Order createGuestOrder(CreateGuestOrderCommand command) {
        Objects.requireNonNull(command, "command is required");
        return orderCreationService.create(new CreatePricedOrderRequest(
                command.pricingRequest(), command.legalEntityId(), command.kitchenId(),
                null, command.guestCustomerData()));
    }
}
