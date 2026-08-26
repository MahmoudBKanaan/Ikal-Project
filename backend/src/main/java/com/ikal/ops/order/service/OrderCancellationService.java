package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface OrderCancellationService {
    OrderTransitionResult cancelOrder(UUID orderId, CurrentUser user);

    default OrderTransitionResult cancelOrder(UUID orderId, CurrentUser user, String reason) {
        return cancelOrder(orderId, user);
    }
}
