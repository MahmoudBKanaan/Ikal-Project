package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface OrderRefundRequestService {
    OrderTransitionResult requestRefund(UUID orderId, CurrentUser user);

    OrderTransitionResult rejectRefund(UUID orderId, String reason, CurrentUser user);
}
