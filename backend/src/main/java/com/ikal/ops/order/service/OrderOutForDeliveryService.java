package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface OrderOutForDeliveryService {
    OrderTransitionResult markOutForDelivery(UUID orderId, CurrentUser user);
}
