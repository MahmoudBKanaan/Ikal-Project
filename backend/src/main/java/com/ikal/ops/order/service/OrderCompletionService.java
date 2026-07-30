package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface OrderCompletionService {
    OrderTransitionResult completeOrder(UUID orderId, CurrentUser user);
}
