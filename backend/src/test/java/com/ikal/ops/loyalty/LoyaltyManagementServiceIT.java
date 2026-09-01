package com.ikal.ops.loyalty;

import static com.ikal.ops.loyalty.dto.LoyaltyDtos.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.loyalty.service.LoyaltyManagementService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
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
        "ikal.object-storage.region=local"
})
@Transactional
class LoyaltyManagementServiceIT {
    @Autowired LoyaltyManagementService loyalty;
    @Autowired JdbcTemplate jdbc;

    @Test
    void earningRedemptionExpiryRefundAdjustmentsAndLedgersReconcile() {
        UserScope scope = jdbc.query("""
                SELECT id,ikal_company_id FROM app_users
                WHERE deleted_at IS NULL ORDER BY created_at,id LIMIT 1
                """, rs -> {
            if (!rs.next()) throw new IllegalStateException("dev seed requires an app user");
            return new UserScope(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class));
        });
        UUID customerId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO customers(id,ikal_company_id,full_name,phone,status,created_by,updated_by)
                VALUES (?,?,?,?,'ACTIVE',?,?)
                """, customerId, scope.companyId(), "Loyalty lifecycle IT",
                "+9665" + customerId.toString().replace("-", "").substring(0, 8),
                scope.userId(), scope.userId());
        CurrentUser actor = new CurrentUser(scope.userId(), scope.companyId(), "loyalty-it",
                Set.of("loyalty.account.read", "loyalty.manage", "loyalty.points.adjust",
                        "wallet.adjust"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, scope.companyId())));
        Instant now = Instant.now();

        assertThat(loyalty.rules(null, null, actor)).isNotNull();
        assertThat(loyalty.tiers(actor)).isNotNull();
        assertThat(loyalty.searchCustomers(null, actor)).isNotNull();

        loyalty.earn(customerId, event(100, "ORDER", "earn-1", now.plus(30, ChronoUnit.DAYS)), actor);
        loyalty.redeem(customerId, event(30, "ORDER", "redeem-1", null), actor);
        loyalty.earn(customerId, event(20, "ORDER", "expire-1", now.minus(1, ChronoUnit.DAYS)), actor);
        assertThat(loyalty.expireDue(now, actor)).isGreaterThanOrEqualTo(1);
        loyalty.refundPoints(customerId, event(10, "ORDER", "refund-1", null), actor);
        LoyaltyAccountResponse points = loyalty.adjustPoints(customerId,
                new PointsAdjustmentRequest(5L, "MANUAL_ADJUSTMENT", "SUPPORT_CASE", "case-1",
                        "Approved goodwill", "audit-points-1", "CONFIRM", null), actor);

        assertThat(points.pointsBalance()).isEqualTo(85);
        assertThat(points.ledger()).extracting(LoyaltyLedgerEntry::transactionType)
                .contains("EARN", "REDEEM", "EXPIRE", "REFUND", "MANUAL_ADJUSTMENT");
        assertThat(loyalty.reconcile(customerId, actor).loyaltyReconciled()).isTrue();

        loyalty.adjustWallet(customerId, wallet("100.2500", "wallet-credit-1"), actor);
        loyalty.refundWallet(customerId, new WalletEventRequest(new BigDecimal("25.0000"),
                "ORDER", "wallet-refund-1", "Order refund", "audit-wallet-refund"), actor);
        WalletAccountResponse wallet = loyalty.adjustWallet(customerId,
                wallet("-5.0000", "wallet-debit-1"), actor);
        assertThat(wallet.balance()).isEqualTo("120.2500");
        assertThat(wallet.ledger()).extracting(WalletLedgerEntry::transactionType)
                .contains("REFUND", "MANUAL_ADJUSTMENT");
        assertThat(loyalty.reconcile(customerId, actor).walletReconciled()).isTrue();
    }

    private static PointsEventRequest event(long points, String sourceType, String sourceId,
            Instant expiry) {
        return new PointsEventRequest(points, sourceType, sourceId, "Lifecycle test",
                "audit-" + sourceId, expiry);
    }

    private static WalletAdjustmentRequest wallet(String amount, String sourceId) {
        return new WalletAdjustmentRequest(new BigDecimal(amount), "MANUAL_ADJUSTMENT",
                "SUPPORT_CASE", sourceId, "Approved wallet adjustment",
                "audit-" + sourceId, "CONFIRM");
    }

    private record UserScope(UUID userId, UUID companyId) {}
}
