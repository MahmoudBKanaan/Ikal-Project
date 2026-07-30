package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists the order aggregate and immutable snapshots produced from server-owned data. */
@Service
public class DefaultOrderCreationService implements OrderCreationService {
    private final OrderPricingEngine pricingEngine;
    private final OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemModifierRepository modifierRepository;

    public DefaultOrderCreationService(
            OrderPricingEngine pricingEngine,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderItemModifierRepository modifierRepository) {
        this.pricingEngine = Objects.requireNonNull(pricingEngine, "pricingEngine is required");
        this.kitchenAvailabilityValidator = Objects.requireNonNull(
                kitchenAvailabilityValidator, "kitchenAvailabilityValidator is required");
        this.menuItemRepository = Objects.requireNonNull(
                menuItemRepository, "menuItemRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.orderItemRepository = Objects.requireNonNull(
                orderItemRepository, "orderItemRepository is required");
        this.modifierRepository = Objects.requireNonNull(
                modifierRepository, "modifierRepository is required");
    }

    @Override
    @Transactional
    public Order create(CreatePricedOrderRequest request) {
        Objects.requireNonNull(request, "request is required");
        CreateOrderCommand command = request.pricingRequest().command();
        UUID companyId = request.pricingRequest().ikalCompanyId();
        UUID actorId = request.pricingRequest().user().userId();

        kitchenAvailabilityValidator.validate(companyId, command.brandId(), command.outletId(),
                request.kitchenId());
        OrderPricingResult pricing = pricingEngine.price(request.pricingRequest());

        Order order = new Order(companyId, request.legalEntityId(), command.brandId(),
                command.outletId(), request.kitchenId(), request.customerId(),
                command.salesChannelId(), command.orderType(), pricing.subtotal(),
                pricing.discountTotal(), pricing.deliveryFee(), pricing.taxTotal(),
                pricing.grandTotal(), pricing.currency(), command.customerNote());
        if (request.guestCustomerData() != null) {
            order.attachGuestCustomerData(request.guestCustomerData());
        }
        order.markCreated(actorId);
        Order savedOrder = Objects.requireNonNull(
                orderRepository.saveAndFlush(order), "saved order is required");
        UUID orderId = Objects.requireNonNull(savedOrder.getId(), "saved order id is required");

        for (int index = 0; index < command.items().size(); index++) {
            persistLine(orderId, companyId, command.brandId(), command.items().get(index),
                    pricing.pricedItems().get(index),
                    pricing.modifierSelections().get(index).modifiers(), actorId);
        }
        return savedOrder;
    }

    private void persistLine(UUID orderId, UUID companyId, UUID brandId,
            CreateOrderItemCommand requested, ServerPricedOrderItem priced,
            List<ValidatedModifier> modifiers, UUID actorId) {
        MenuItem menuItem = menuItemRepository.findAccessibleById(requested.menuItemId())
                .orElseThrow(DefaultOrderCreationService::itemUnavailable);
        if (!menuItem.getIkalCompanyId().equals(companyId)
                || !menuItem.getBrandId().equals(brandId)) {
            throw itemUnavailable();
        }

        BigDecimal unitPrice = priced.baseUnitPrice();
        for (BigDecimal delta : priced.modifierPriceDeltas()) {
            unitPrice = unitPrice.add(delta);
        }
        for (BigDecimal delta : priced.specificationPriceDeltas()) {
            unitPrice = unitPrice.add(delta);
        }
        unitPrice = MoneyValues.requireNonNegative(unitPrice);

        OrderItem orderItem = new OrderItem(orderId, requested.menuItemId(),
                menuItem.getProductId(), menuItem.getDisplayNameEn(), menuItem.getDisplayNameAr(),
                requested.quantity(), unitPrice);
        orderItem.markCreated(actorId);
        OrderItem savedItem = Objects.requireNonNull(
                orderItemRepository.saveAndFlush(orderItem), "saved order item is required");
        UUID orderItemId = Objects.requireNonNull(
                savedItem.getId(), "saved order item id is required");

        List<OrderItemModifier> snapshots = new ArrayList<>(modifiers.size());
        for (ValidatedModifier modifier : modifiers) {
            OrderItemModifier snapshot = new OrderItemModifier(orderItemId,
                    modifier.modifierId(), modifier.nameEn(), modifier.nameAr(),
                    modifier.priceDelta());
            snapshot.markCreated(actorId);
            snapshots.add(snapshot);
        }
        if (!snapshots.isEmpty()) {
            modifierRepository.saveAll(snapshots);
        }
    }

    private static IllegalArgumentException itemUnavailable() {
        return new IllegalArgumentException("Menu item is unavailable");
    }
}
