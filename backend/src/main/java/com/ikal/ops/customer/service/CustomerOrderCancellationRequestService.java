package com.ikal.ops.customer.service;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface CustomerOrderCancellationRequestService {
    OrderTransitionResult requestCancellation(UUID orderId, CurrentUser user);
}
