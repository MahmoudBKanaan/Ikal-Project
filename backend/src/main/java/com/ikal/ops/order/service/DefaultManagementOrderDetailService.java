package com.ikal.ops.order.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.dto.ManagementOrderItemDetail;
import com.ikal.ops.order.dto.ManagementOrderItemModifierDetail;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultManagementOrderDetailService implements ManagementOrderDetailService {
    private static final String ORDER_READ = "orders.order.read";

    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;
    private final OrderItemModifierRepository modifierRepository;
    private final PermissionService permissionService;

    public DefaultManagementOrderDetailService(OrderRepository orderRepository,
            OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            PermissionService permissionService) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(
                modifierRepository, "modifierRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public ManagementOrderDetail getOrder(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultManagementOrderDetailService::unavailable);
        authorize(order, user);

        List<ManagementOrderItemDetail> items = new ArrayList<>();
        for (OrderItem item : itemRepository
                .findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId)) {
            List<ManagementOrderItemModifierDetail> modifiers = modifierRepository
                    .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                    .stream().map(DefaultManagementOrderDetailService::modifierDetail).toList();
            items.add(new ManagementOrderItemDetail(item.getId(), item.getMenuItemId(),
                    item.getProductId(), item.getItemNameSnapshotEn(),
                    item.getItemNameSnapshotAr(), item.getQuantity(), item.getUnitPrice(),
                    item.getTotalPrice(), item.getStatus(), modifiers));
        }
        return new ManagementOrderDetail(order.getId(), order.getLegalEntityId(),
                order.getBrandId(), order.getOutletId(), order.getKitchenId(),
                order.getCustomerId(), order.getSalesChannelId(), order.getOrderType(),
                order.getStatus(), order.getSubtotal(), order.getDiscountTotal(),
                order.getDeliveryFee(), order.getTaxTotal(), order.getGrandTotal(),
                order.getCurrency(), order.getCustomerNote(), order.getPlacedAt(),
                order.getCreatedAt(), items);
    }

    private void authorize(Order order, CurrentUser user) {
        boolean hasNarrowScope = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty()
                || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        RequiredScope scope = null;
        if (order.getKitchenId() != null
                && user.allowedKitchenIds().contains(order.getKitchenId())) {
            scope = RequiredScope.kitchen(order.getKitchenId());
        } else if (order.getOutletId() != null
                && user.allowedOutletIds().contains(order.getOutletId())) {
            scope = RequiredScope.outlet(order.getOutletId());
        } else if (order.getBrandId() != null
                && user.allowedBrandIds().contains(order.getBrandId())) {
            scope = RequiredScope.brand(order.getBrandId());
        } else if (order.getLegalEntityId() != null
                && user.allowedLegalEntityIds().contains(order.getLegalEntityId())) {
            scope = RequiredScope.legalEntity(order.getLegalEntityId());
        } else if (user.isCeo() || !hasNarrowScope) {
            scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        }
        if (scope == null) {
            permissionService.require(user, ORDER_READ,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, ORDER_READ, scope);
    }

    private static ManagementOrderItemModifierDetail modifierDetail(OrderItemModifier modifier) {
        return new ManagementOrderItemModifierDetail(modifier.getId(), modifier.getModifierId(),
                modifier.getModifierNameSnapshotEn(), modifier.getModifierNameSnapshotAr(),
                modifier.getPriceDeltaSnapshot());
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
