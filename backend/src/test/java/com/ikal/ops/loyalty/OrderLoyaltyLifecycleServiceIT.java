package com.ikal.ops.loyalty;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.loyalty.service.JdbcOrderLoyaltyLifecycleService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://127.0.0.1:5433/ikal_ops_dev}",
        "spring.datasource.username=${TEST_DB_USER:ikal}",
        "spring.datasource.password=${TEST_DB_PASSWORD:ikal_dev_password}",
        "spring.data.redis.host=${REDIS_HOST:127.0.0.1}",
        "spring.data.redis.port=${REDIS_PORT:6380}",
        "ikal.object-storage.enabled=true",
        "ikal.object-storage.endpoint=http://127.0.0.1:10000",
        "ikal.object-storage.internal-endpoint=http://127.0.0.1:10000",
        "ikal.object-storage.access-key=ikal-dev",
        "ikal.object-storage.secret-key=ikal-dev-secret",
        "ikal.object-storage.bucket=ikal-dev",
        "ikal.object-storage.region=local",
        "ikal.loyalty.reconcile-initial-delay-ms=3600000"
})
@Transactional
class OrderLoyaltyLifecycleServiceIT {
    @Autowired JdbcOrderLoyaltyLifecycleService loyalty;
    @Autowired OrderRepository orders;
    @Autowired JdbcTemplate jdbc;

    @Test
    void snapshotsAwardsIdempotentlyAndReversesPartialThenFullRefund() {
        Scope scope = scope();
        Instant placedAt = Instant.now().minus(5, ChronoUnit.MINUTES);
        UUID customerId = customer(scope);
        jdbc.update("UPDATE loyalty_rules SET status='INACTIVE' WHERE ikal_company_id=?",
                scope.companyId());
        UUID ruleId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO loyalty_rules
                  (id,ikal_company_id,brand_id,code,rule_version,name_en,name_ar,rule_type,
                   points_per_sar,minimum_points,scope_type,scope_id,valid_from,status,
                   created_by,updated_by)
                VALUES (?,?,?,'ORDER-EARN-IT',1,'Order earn IT','اختبار نقاط الطلب','EARN',
                        5,0,'BRAND',?,?,'ACTIVE',?,?)
                """, ruleId, scope.companyId(), scope.brandId(), scope.brandId(),
                Timestamp.from(placedAt.minus(1, ChronoUnit.HOURS)),
                scope.userId(), scope.userId());
        UUID orderId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO orders
                  (id,ikal_company_id,brand_id,outlet_id,customer_id,sales_channel_id,
                   order_type,status,subtotal,discount_total,delivery_fee,tax_total,
                   grand_total,currency,placed_at,created_by,updated_by)
                VALUES (?,?,?,?,?,?,'PICKUP','COMPLETED',15,0,0,2.25,17.25,'SAR',?,?,?)
                """, orderId, scope.companyId(), scope.brandId(), scope.outletId(), customerId,
                scope.salesChannelId(), Timestamp.from(placedAt), scope.userId(), scope.userId());
        Order order = orders.findById(orderId).orElseThrow();

        loyalty.captureForOrder(order, scope.userId());
        assertThat(loyalty.awardForCompletedOrder(order, scope.userId())).isEqualTo(86);
        assertThat(loyalty.awardForCompletedOrder(order, scope.userId())).isZero();
        assertThat(balance(customerId)).isEqualTo(86);

        assertThat(loyalty.reverseForRefund(order, new BigDecimal("5.0000"), false,
                "partial-refund-it", scope.userId())).isEqualTo(24);
        assertThat(balance(customerId)).isEqualTo(62);
        assertThat(loyalty.reverseForRefund(order, new BigDecimal("12.2500"), true,
                "full-refund-it", scope.userId())).isEqualTo(62);
        assertThat(loyalty.reverseForRefund(order, new BigDecimal("12.2500"), true,
                "full-refund-it", scope.userId())).isZero();
        assertThat(balance(customerId)).isZero();
        assertThat(jdbc.queryForObject("""
                SELECT COALESCE(sum(allocation.points),0)
                FROM loyalty_point_allocations allocation
                JOIN loyalty_transactions credit
                  ON credit.id=allocation.credit_transaction_id
                WHERE credit.source_type='ORDER' AND credit.source_id=?
                """, Long.class, orderId.toString())).isEqualTo(86);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM loyalty_transactions entry
                JOIN customer_loyalty_accounts account ON account.id=entry.account_id
                WHERE account.customer_id=? AND entry.source_type IN ('ORDER','ORDER_REFUND')
                """, Integer.class, customerId)).isEqualTo(3);
        assertThat(jdbc.queryForObject("""
                SELECT status FROM order_loyalty_accruals WHERE order_id=?
                """, String.class, orderId)).isEqualTo("REVERSED");
    }

    private long balance(UUID customerId) {
        return jdbc.queryForObject("""
                SELECT balance.points_balance FROM loyalty_account_balances balance
                JOIN customer_loyalty_accounts account ON account.id=balance.account_id
                WHERE account.customer_id=?
                """, Long.class, customerId);
    }

    private UUID customer(Scope scope) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO customers
                  (id,ikal_company_id,full_name,phone,status,created_by,updated_by)
                VALUES (?,?,?,?,'ACTIVE',?,?)
                """, id, scope.companyId(), "Order loyalty lifecycle IT",
                "+9665" + id.toString().replace("-", "").substring(0, 8),
                scope.userId(), scope.userId());
        return id;
    }

    private Scope scope() {
        return jdbc.query("""
                SELECT user_account.id,user_account.ikal_company_id,brand.id,outlet.id,channel.id
                FROM app_users user_account
                JOIN brands brand ON brand.ikal_company_id=user_account.ikal_company_id
                  AND brand.deleted_at IS NULL
                JOIN outlets outlet ON outlet.ikal_company_id=user_account.ikal_company_id
                  AND outlet.brand_id=brand.id AND outlet.deleted_at IS NULL
                CROSS JOIN sales_channels channel
                WHERE user_account.deleted_at IS NULL
                  AND channel.status='ACTIVE' AND channel.deleted_at IS NULL
                ORDER BY user_account.created_at,brand.created_at,outlet.created_at,channel.created_at
                LIMIT 1
                """, rs -> {
            if (!rs.next()) throw new IllegalStateException("dev seed scope is required");
            return new Scope(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                    rs.getObject(3, UUID.class), rs.getObject(4, UUID.class),
                    rs.getObject(5, UUID.class));
        });
    }

    private record Scope(UUID userId, UUID companyId, UUID brandId,
            UUID outletId, UUID salesChannelId) { }
}
