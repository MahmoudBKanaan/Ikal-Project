package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

/**
 * Explicitly routes an accepted order to its assigned kitchen.
 *
 * <p>For the SKB MVP, the order in {@code SENT_TO_KITCHEN}, {@code PREPARING}, or {@code READY}
 * state is the operations-board work item. A separate kitchen-ticket aggregate is intentionally
 * deferred until the board requires ticket-specific state or lifecycle independent of the order.
 */
public interface OrderKitchenDispatchService {
    OrderTransitionResult sendToKitchen(UUID orderId, CurrentUser user);
}
