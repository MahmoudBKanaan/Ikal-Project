package com.ikal.ops.loyalty.service;

import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderLoyaltyLifecycleService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Repairs missed in-process loyalty effects without duplicating ledger entries. */
@Component
public class OrderLoyaltyReconciler {
    private static final Logger LOG = LoggerFactory.getLogger(OrderLoyaltyReconciler.class);
    private final ObjectProvider<JdbcTemplate> jdbcProvider;
    private final ObjectProvider<OrderRepository> ordersProvider;
    private final ObjectProvider<OrderLoyaltyLifecycleService> loyaltyProvider;

    public OrderLoyaltyReconciler(ObjectProvider<JdbcTemplate> jdbcProvider,
            ObjectProvider<OrderRepository> ordersProvider,
            ObjectProvider<OrderLoyaltyLifecycleService> loyaltyProvider) {
        this.jdbcProvider = Objects.requireNonNull(jdbcProvider);
        this.ordersProvider = Objects.requireNonNull(ordersProvider);
        this.loyaltyProvider = Objects.requireNonNull(loyaltyProvider);
    }

    @Scheduled(initialDelayString = "${ikal.loyalty.reconcile-initial-delay-ms:2000}",
            fixedDelayString = "${ikal.loyalty.reconcile-delay-ms:30000}")
    public void reconcile() {
        JdbcTemplate jdbc = jdbcProvider.getIfAvailable();
        OrderRepository orders = ordersProvider.getIfAvailable();
        OrderLoyaltyLifecycleService loyalty = loyaltyProvider.getIfAvailable();
        if (jdbc == null || orders == null || loyalty == null) {
            LOG.debug("Skipping loyalty reconciliation because persistence adapters are disabled");
            return;
        }
        List<UUID> awardIds = jdbc.queryForList("""
                SELECT o.id FROM orders o
                LEFT JOIN order_loyalty_accruals accrual ON accrual.order_id=o.id
                WHERE o.customer_id IS NOT NULL AND o.deleted_at IS NULL
                  AND o.status IN ('COMPLETED','REFUND_REQUESTED')
                  AND (accrual.id IS NULL OR accrual.status='PENDING')
                ORDER BY o.placed_at,o.id LIMIT 100
                """, UUID.class);
        for (UUID orderId : awardIds) processAward(orderId, orders, loyalty);

        List<UUID> reversalIds = jdbc.queryForList("""
                SELECT o.id FROM orders o
                JOIN order_loyalty_accruals accrual ON accrual.order_id=o.id
                WHERE o.customer_id IS NOT NULL AND o.deleted_at IS NULL
                  AND o.status='REFUNDED'
                  AND accrual.status IN ('AWARDED','PARTIALLY_REVERSED')
                ORDER BY o.updated_at,o.id LIMIT 100
                """, UUID.class);
        for (UUID orderId : reversalIds) processReversal(orderId, orders, loyalty);
    }

    private void processAward(UUID orderId, OrderRepository orders,
            OrderLoyaltyLifecycleService loyalty) {
        try {
            orders.findById(orderId).ifPresent(order -> loyalty.awardForCompletedOrder(
                    order, order.getUpdatedBy() == null ? order.getCreatedBy() : order.getUpdatedBy()));
        } catch (RuntimeException exception) {
            LOG.warn("Loyalty award reconciliation failed for order {}", orderId, exception);
        }
    }

    private void processReversal(UUID orderId, OrderRepository orders,
            OrderLoyaltyLifecycleService loyalty) {
        try {
            orders.findById(orderId).ifPresent(order -> loyalty.reverseForRefund(order,
                    order.getGrandTotal(), true, "reconcile-" + orderId,
                    order.getUpdatedBy() == null ? order.getCreatedBy() : order.getUpdatedBy()));
        } catch (RuntimeException exception) {
            LOG.warn("Loyalty reversal reconciliation failed for order {}", orderId, exception);
        }
    }
}
