package com.ikal.ops.platformorder.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.*;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.*;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates and places the authoritative order using server pricing in one transaction. */
@Service
public class PlatformOrderCreator {
    private final CustomerOrderPricingContextFactory pricing;
    private final OrderIssuingLegalEntityResolver legalEntities;
    private final OrderCreationService orders;
    private final OrderRepository repository;
    private final Clock clock;

    public PlatformOrderCreator(CustomerOrderPricingContextFactory pricing,
            OrderIssuingLegalEntityResolver legalEntities, OrderCreationService orders,
            OrderRepository repository, Clock clock) {
        this.pricing=pricing; this.legalEntities=legalEntities; this.orders=orders;
        this.repository=repository; this.clock=clock;
    }

    @Transactional
    public UUID create(CreateOrderCommand command, UUID kitchenId, CurrentUser user) {
        UUID legalEntityId=legalEntities.resolve(user.ikalCompanyId(),command.brandId(),command.outletId());
        Order order=orders.create(new CreatePricedOrderRequest(
                pricing.create(command,user),legalEntityId,kitchenId,null));
        order.place(clock.instant());
        order.markUpdated(user.userId());
        return repository.saveAndFlush(order).getId();
    }
}
