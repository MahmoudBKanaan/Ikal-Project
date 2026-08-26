package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.CreateGuestOrderCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Delegates guest checkout to the same authoritative transactional order creator. */
@Service
public class DefaultGuestOrderCreationService implements GuestOrderCreationService {
    private final OrderCreationService orderCreationService;
    private final OrderIssuingLegalEntityResolver legalEntityResolver;

    public DefaultGuestOrderCreationService(OrderCreationService orderCreationService) {
        this(orderCreationService, null);
    }

    @Autowired
    public DefaultGuestOrderCreationService(
            OrderCreationService orderCreationService,
            OrderIssuingLegalEntityResolver legalEntityResolver) {
        this.orderCreationService = Objects.requireNonNull(
                orderCreationService, "orderCreationService is required");
        this.legalEntityResolver = legalEntityResolver;
    }

    @Override
    public Order createGuestOrder(CreateGuestOrderCommand command) {
        Objects.requireNonNull(command, "command is required");
        UUID legalEntityId = legalEntityResolver == null
                ? command.legalEntityId()
                : legalEntityResolver.resolve(
                        command.pricingRequest().ikalCompanyId(),
                        command.pricingRequest().command().brandId(),
                        command.pricingRequest().command().outletId());
        return orderCreationService.create(new CreatePricedOrderRequest(
                command.pricingRequest(), legalEntityId, command.kitchenId(),
                null, command.guestCustomerData()));
    }
}
