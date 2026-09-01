package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import java.math.BigDecimal;
import java.util.UUID;

/** Durable, idempotent loyalty effects owned by the order lifecycle. */
public interface OrderLoyaltyLifecycleService {
    void captureForOrder(Order order, UUID actorUserId);
    long awardForCompletedOrder(Order order, UUID actorUserId);
    long reverseForRefund(Order order, BigDecimal refundedAmount, boolean fullRefund,
            String refundReference, UUID actorUserId);
    void voidForCancelledOrder(Order order, UUID actorUserId);

    OrderLoyaltyLifecycleService NONE = new OrderLoyaltyLifecycleService() {
        @Override public void captureForOrder(Order order, UUID actorUserId) { }
        @Override public long awardForCompletedOrder(Order order, UUID actorUserId) { return 0; }
        @Override public long reverseForRefund(Order order, BigDecimal refundedAmount,
                boolean fullRefund, String refundReference, UUID actorUserId) { return 0; }
        @Override public void voidForCancelledOrder(Order order, UUID actorUserId) { }
    };
}
