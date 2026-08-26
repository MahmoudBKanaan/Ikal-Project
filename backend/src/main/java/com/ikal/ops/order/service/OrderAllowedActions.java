package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderManagementAction;
import java.time.Instant;
import java.util.List;

/** One authoritative mapping from order state to management actions. */
public final class OrderAllowedActions {
    private OrderAllowedActions() { }

    public static List<OrderManagementAction> forOrder(Order order) {
        return forOrder(order, Instant.now());
    }

    public static List<OrderManagementAction> forOrder(Order order, Instant now) {
        return switch (order.getStatus()) {
            case PLACED -> List.of(OrderManagementAction.ACCEPT, OrderManagementAction.CANCEL);
            case ACCEPTED -> List.of(
                    OrderManagementAction.SEND_TO_KITCHEN, OrderManagementAction.CANCEL);
            case SENT_TO_KITCHEN -> List.of(OrderManagementAction.MARK_PREPARING);
            case PREPARING -> order.isPreparationComplete(now)
                    ? List.of(OrderManagementAction.MARK_READY) : List.of();
            case READY -> supportsDelivery(order.getOrderType())
                    ? List.of(OrderManagementAction.OUT_FOR_DELIVERY)
                    : List.of(OrderManagementAction.COMPLETE);
            case OUT_FOR_DELIVERY -> List.of(OrderManagementAction.COMPLETE);
            default -> List.of();
        };
    }

    private static boolean supportsDelivery(OrderType type) {
        return type == OrderType.DELIVERY || type == OrderType.PLATFORM_DELIVERY;
    }
}
