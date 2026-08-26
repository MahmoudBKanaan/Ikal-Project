package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.delivery.service.DeliveryProvisioningService;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.BranchAvailabilityRepository;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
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
    private final KitchenRepository kitchenRepository;
    private final BranchAvailabilityRepository availabilityRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemModifierRepository modifierRepository;
    private final OrderItemSpecificationOptionRepository specificationOptionRepository;
    private final OrderOfferSnapshotService offerSnapshots;
    private DeliveryProvisioningService deliveryProvisioning;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderCreationService(
            OrderPricingEngine pricingEngine,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationOptionRepository,
            OrderOfferSnapshotService offerSnapshots,
            KitchenRepository kitchenRepository,
            BranchAvailabilityRepository availabilityRepository) {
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
        this.specificationOptionRepository = Objects.requireNonNull(
                specificationOptionRepository, "specificationOptionRepository is required");
        this.offerSnapshots = Objects.requireNonNull(offerSnapshots, "offerSnapshots is required");
        this.kitchenRepository = kitchenRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setDeliveryProvisioning(DeliveryProvisioningService deliveryProvisioning) {
        this.deliveryProvisioning = deliveryProvisioning;
    }

    public DefaultOrderCreationService(
            OrderPricingEngine pricingEngine,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationOptionRepository) {
        this(pricingEngine, kitchenAvailabilityValidator, menuItemRepository, orderRepository,
                orderItemRepository, modifierRepository, specificationOptionRepository,
                OrderOfferSnapshotService.NONE, null, null);
    }

    DefaultOrderCreationService(OrderPricingEngine pricingEngine,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            MenuItemRepository menuItemRepository, OrderRepository orderRepository,
            OrderItemRepository orderItemRepository, OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationOptionRepository,
            OrderOfferSnapshotService offerSnapshots) {
        this(pricingEngine, kitchenAvailabilityValidator, menuItemRepository, orderRepository,
                orderItemRepository, modifierRepository, specificationOptionRepository,
                offerSnapshots, null, null);
    }

    @Override
    @Transactional
    public Order create(CreatePricedOrderRequest request) {
        Objects.requireNonNull(request, "request is required");
        CreateOrderCommand command = request.pricingRequest().command();
        UUID companyId = request.pricingRequest().ikalCompanyId();
        UUID actorId = request.pricingRequest().user().userId();

        OrderPricingResult pricing = pricingEngine.price(request.pricingRequest());

        List<UUID> lineKitchenIds = command.items().stream()
                .map(item -> resolveKitchen(companyId, command.brandId(), command.outletId(),
                        item.menuItemId(), request.kitchenId()))
                .toList();
        UUID headerKitchenId = lineKitchenIds.stream().distinct().limit(2).count() == 1
                ? lineKitchenIds.getFirst() : null;

        Order order = new Order(companyId, request.legalEntityId(), command.brandId(),
                command.outletId(), headerKitchenId, request.customerId(),
                command.salesChannelId(), command.orderType(), pricing.subtotal(),
                pricing.discountTotal(), pricing.deliveryFee(), pricing.taxTotal(),
                pricing.grandTotal(), pricing.currency(), command.customerNote());
        if (request.guestCustomerData() != null) {
            order.attachGuestCustomerData(request.guestCustomerData());
        }
        if (request.deliveryAddress() != null) {
            order.attachDeliveryAddress(request.deliveryAddress());
        }
        order.markCreated(actorId);
        Order savedOrder = Objects.requireNonNull(
                orderRepository.saveAndFlush(order), "saved order is required");
        UUID orderId = Objects.requireNonNull(savedOrder.getId(), "saved order id is required");

        for (int index = 0; index < command.items().size(); index++) {
            persistLine(orderId, companyId, command.brandId(), command.items().get(index),
                    pricing.pricedItems().get(index),
                    pricing.modifierSelections().get(index).modifiers(),
                    pricing.specificationSelections().get(index).options(), lineKitchenIds.get(index), actorId);
        }
        offerSnapshots.persist(savedOrder, request.customerId(), pricing.appliedOffers());
        if (deliveryProvisioning != null) {
            deliveryProvisioning.provision(savedOrder, actorId);
        }
        return savedOrder;
    }

    private void persistLine(UUID orderId, UUID companyId, UUID brandId,
            CreateOrderItemCommand requested, ServerPricedOrderItem priced,
            List<ValidatedModifier> modifiers,
            List<ValidatedSpecificationOption> specificationOptions, UUID kitchenId, UUID actorId) {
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

        OrderItem orderItem = new OrderItem(orderId, requested.menuItemId(), kitchenId,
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
        List<OrderItemSpecificationOption> optionSnapshots = new ArrayList<>(specificationOptions.size());
        for (ValidatedSpecificationOption option : specificationOptions) {
            OrderItemSpecificationOption snapshot = new OrderItemSpecificationOption(orderItemId,
                    option.specificationId(), option.optionId(), option.specificationNameEn(),
                    option.specificationNameAr(), option.optionNameEn(), option.optionNameAr(),
                    option.priceDelta());
            snapshot.markCreated(actorId);
            optionSnapshots.add(snapshot);
        }
        if (!optionSnapshots.isEmpty()) specificationOptionRepository.saveAll(optionSnapshots);
    }

    private UUID resolveKitchen(UUID companyId, UUID brandId, UUID outletId, UUID menuItemId,
            UUID legacyKitchenId) {
        if (kitchenRepository == null) {
            kitchenAvailabilityValidator.validate(companyId, brandId, outletId, legacyKitchenId);
            return legacyKitchenId == null ? new UUID(0L, 0L) : legacyKitchenId;
        }
        MenuItem item = menuItemRepository.findAccessibleById(menuItemId)
                .filter(candidate -> candidate.getIkalCompanyId().equals(companyId))
                .filter(candidate -> candidate.getBrandId().equals(brandId))
                .orElseThrow(DefaultOrderCreationService::itemUnavailable);
        if (availabilityRepository != null) {
            UUID selectedKitchenId = availabilityRepository
                    .findAccessibleByMenuItemIdAndOutletId(menuItemId, outletId)
                    .filter(availability -> availability.isAvailable()
                            && availability.getKitchenId() != null)
                    .map(availability -> availability.getKitchenId())
                    .orElseThrow(DefaultOrderCreationService::itemUnavailable);
            Kitchen selectedKitchen = kitchenRepository.findAccessibleById(selectedKitchenId)
                    .filter(candidate -> candidate.belongsToIkalCompany(companyId))
                    .filter(candidate -> candidate.belongsToOutlet(outletId))
                    .filter(candidate -> candidate.getStatus()
                            == com.ikal.ops.kitchen.domain.KitchenStatus.ACTIVE)
                    .orElseThrow(DefaultOrderCreationService::itemUnavailable);
            kitchenAvailabilityValidator.validate(
                    companyId, brandId, outletId, selectedKitchen.getId());
            return selectedKitchen.getId();
        }
        Kitchen kitchen = kitchenRepository.findActiveByOutletAndRoutingKey(
                        companyId, outletId, item.getKitchenRoutingKey())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No active " + item.getKitchenRoutingKey() + " kitchen exists at the selected outlet"));
        kitchenAvailabilityValidator.validate(companyId, brandId, outletId, kitchen.getId());
        return kitchen.getId();
    }

    private static IllegalArgumentException itemUnavailable() {
        return new IllegalArgumentException("Menu item is unavailable");
    }
}
