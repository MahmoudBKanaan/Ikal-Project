package com.ikal.ops.loyalty.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.service.OrderLoyaltyLifecycleService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JdbcOrderLoyaltyLifecycleService implements OrderLoyaltyLifecycleService {
    private static final String SAR = "SAR";
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public JdbcOrderLoyaltyLifecycleService(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
    }

    @Override
    @Transactional
    public void captureForOrder(Order order, UUID actorUserId) {
        Objects.requireNonNull(order, "order is required");
        if (order.getCustomerId() == null || order.getId() == null
                || order.getGrandTotal().signum() <= 0
                || !SAR.equals(order.getCurrency())) return;
        if (snapshot(order.getId(), false) != null) return;
        Instant effectiveAt = order.getPlacedAt() == null ? Instant.now() : order.getPlacedAt();
        EarnRule rule = matchingEarnRule(order, effectiveAt);
        if (rule == null) return;
        long points = order.getGrandTotal().multiply(rule.pointsPerSar())
                .setScale(0, RoundingMode.FLOOR).longValueExact();
        if (points <= 0) return;
        Integer expiryDays = matchingExpiryDays(order, effectiveAt);
        Instant expiresAt = expiryDays == null ? null : effectiveAt.plusSeconds(
                Math.multiplyExact(expiryDays.longValue(), 86_400L));
        jdbc.update("""
                INSERT INTO order_loyalty_accruals
                  (ikal_company_id,order_id,customer_id,rule_id,rule_code,rule_version,
                   points_per_sar,eligible_amount,currency,points,expires_at,created_by,updated_by)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                ON CONFLICT (order_id) DO NOTHING
                """, order.getIkalCompanyId(), order.getId(), order.getCustomerId(), rule.id(),
                rule.code(), rule.version(), rule.pointsPerSar(), order.getGrandTotal(),
                order.getCurrency(), points, dbTime(expiresAt), actorUserId, actorUserId);
    }

    @Override
    @Transactional
    public long awardForCompletedOrder(Order order, UUID actorUserId) {
        Objects.requireNonNull(order, "order is required");
        if (order.getCustomerId() == null) return 0;
        if (order.getStatus() != OrderStatus.COMPLETED
                && order.getStatus() != OrderStatus.REFUND_REQUESTED
                && order.getStatus() != OrderStatus.REFUNDED) return 0;
        captureForOrder(order, actorUserId);
        Accrual accrual = snapshot(order.getId(), true);
        if (accrual == null || !"PENDING".equals(accrual.status())) return 0;
        UUID accountId = loyaltyAccountId(order, actorUserId);
        PostedTransaction posted = insertTransaction(accountId, order.getIkalCompanyId(),
                "EARN", accrual.points(), "ORDER", order.getId().toString(),
                "Points earned for completed order " + order.getOrderNumber(),
                "order-loyalty:" + order.getId(), accrual.expiresAt(), actorUserId);
        if (posted.points() != accrual.points()) {
            throw new IllegalStateException("Existing order loyalty award is inconsistent");
        }
        jdbc.update("""
                UPDATE order_loyalty_accruals
                SET status='AWARDED',awarded_transaction_id=?,updated_at=now(),updated_by=?,
                    version=version+1 WHERE id=? AND status='PENDING'
                """, posted.id(), actorUserId, accrual.id());
        synchronizeSummary(accountId);
        if (posted.inserted()) record(order, actorUserId, "loyalty.points.earned");
        return posted.inserted() ? accrual.points() : 0;
    }

    @Override
    @Transactional
    public long reverseForRefund(Order order, BigDecimal refundedAmount, boolean fullRefund,
            String refundReference, UUID actorUserId) {
        Objects.requireNonNull(order, "order is required");
        Objects.requireNonNull(refundedAmount, "refundedAmount is required");
        if (refundReference == null || refundReference.isBlank()) {
            throw new IllegalArgumentException("refundReference is required");
        }
        if (order.getCustomerId() == null) return 0;
        awardForCompletedOrder(order, actorUserId);
        Accrual accrual = snapshot(order.getId(), true);
        if (accrual == null || "PENDING".equals(accrual.status())
                || "VOID".equals(accrual.status()) || "REVERSED".equals(accrual.status())) return 0;
        long outstanding = accrual.points() - accrual.reversedPoints();
        long requested = fullRefund ? outstanding : BigDecimal.valueOf(accrual.points())
                .multiply(refundedAmount).divide(accrual.eligibleAmount(), 0, RoundingMode.FLOOR)
                .longValueExact();
        long points = Math.min(outstanding, requested);
        if (points <= 0) return 0;
        UUID accountId = loyaltyAccountId(order, actorUserId);
        PostedTransaction posted = insertTransaction(accountId, order.getIkalCompanyId(),
                "EARN_REVERSAL", -points, "ORDER_REFUND", refundReference.trim(),
                "Earned points reversed for refunded order " + order.getOrderNumber(),
                "order-loyalty-refund:" + order.getId() + ":" + refundReference.trim(),
                null, actorUserId);
        if (!posted.inserted()) return 0;
        jdbc.update("""
                INSERT INTO loyalty_point_allocations
                  (debit_transaction_id,credit_transaction_id,points)
                VALUES (?,?,?) ON CONFLICT DO NOTHING
                """, posted.id(), accrual.awardedTransactionId(), points);
        long reversed = accrual.reversedPoints() + points;
        jdbc.update("""
                UPDATE order_loyalty_accruals
                SET reversed_points=?,status=?,updated_at=now(),updated_by=?,version=version+1
                WHERE id=?
                """, reversed, reversed == accrual.points() ? "REVERSED" : "PARTIALLY_REVERSED",
                actorUserId, accrual.id());
        synchronizeSummary(accountId);
        record(order, actorUserId, "loyalty.points.earn_reversed");
        return points;
    }

    @Override
    @Transactional
    public void voidForCancelledOrder(Order order, UUID actorUserId) {
        if (order.getId() == null) return;
        jdbc.update("""
                UPDATE order_loyalty_accruals
                SET status='VOID',updated_at=now(),updated_by=?,version=version+1
                WHERE order_id=? AND status='PENDING'
                """, actorUserId, order.getId());
    }

    private EarnRule matchingEarnRule(Order order, Instant effectiveAt) {
        return jdbc.query("""
                SELECT id,code,rule_version,points_per_sar
                FROM loyalty_rules
                WHERE ikal_company_id=? AND rule_type='EARN' AND status='ACTIVE'
                  AND valid_from<=? AND (valid_to IS NULL OR valid_to>?)
                  AND (brand_id IS NULL OR brand_id=?)
                  AND (sales_channel_id IS NULL OR sales_channel_id=?)
                  AND (scope_type='IKAL_COMPANY'
                    OR (scope_type='BRAND' AND scope_id=?)
                    OR (scope_type='SALES_CHANNEL' AND scope_id=?))
                ORDER BY CASE scope_type WHEN 'SALES_CHANNEL' THEN 3
                           WHEN 'BRAND' THEN 2 ELSE 1 END DESC,
                         valid_from DESC,rule_version DESC,id
                LIMIT 1
                """, this::earnRule, order.getIkalCompanyId(), dbTime(effectiveAt),
                dbTime(effectiveAt), order.getBrandId(), order.getSalesChannelId(),
                order.getBrandId(), order.getSalesChannelId()).stream().findFirst().orElse(null);
    }

    private Integer matchingExpiryDays(Order order, Instant effectiveAt) {
        return jdbc.query("""
                SELECT expiry_days FROM loyalty_rules
                WHERE ikal_company_id=? AND rule_type='EXPIRY' AND status='ACTIVE'
                  AND valid_from<=? AND (valid_to IS NULL OR valid_to>?)
                  AND (brand_id IS NULL OR brand_id=?)
                  AND (sales_channel_id IS NULL OR sales_channel_id=?)
                  AND (scope_type='IKAL_COMPANY'
                    OR (scope_type='BRAND' AND scope_id=?)
                    OR (scope_type='SALES_CHANNEL' AND scope_id=?))
                ORDER BY CASE scope_type WHEN 'SALES_CHANNEL' THEN 3
                           WHEN 'BRAND' THEN 2 ELSE 1 END DESC,
                         valid_from DESC,rule_version DESC,id
                LIMIT 1
                """, (rs, row) -> rs.getInt(1), order.getIkalCompanyId(), dbTime(effectiveAt),
                dbTime(effectiveAt), order.getBrandId(), order.getSalesChannelId(),
                order.getBrandId(), order.getSalesChannelId()).stream().findFirst().orElse(null);
    }

    private UUID loyaltyAccountId(Order order, UUID actorUserId) {
        jdbc.update("""
                INSERT INTO customer_loyalty_accounts
                  (ikal_company_id,customer_id,created_at,updated_at)
                VALUES (?,?,now(),now()) ON CONFLICT (customer_id) DO NOTHING
                """, order.getIkalCompanyId(), order.getCustomerId());
        return jdbc.queryForObject("""
                SELECT id FROM customer_loyalty_accounts
                WHERE ikal_company_id=? AND customer_id=? FOR UPDATE
                """, UUID.class, order.getIkalCompanyId(), order.getCustomerId());
    }

    private PostedTransaction insertTransaction(UUID accountId, UUID companyId, String type,
            long points, String sourceType, String sourceId, String reason,
            String auditReference, Instant expiresAt, UUID actorUserId) {
        List<PostedTransaction> inserted = jdbc.query("""
                INSERT INTO loyalty_transactions
                  (ikal_company_id,account_id,transaction_type,points,source_type,source_id,
                   reason,audit_reference,expires_at,created_by)
                VALUES (?,?,?,?,?,?,?,?,?,?)
                ON CONFLICT (account_id,transaction_type,source_type,source_id) DO NOTHING
                RETURNING id,points
                """, (rs, row) -> new PostedTransaction(rs.getObject(1, UUID.class),
                        rs.getLong(2), true), companyId, accountId, type, points, sourceType,
                sourceId, reason, auditReference, dbTime(expiresAt), actorUserId);
        if (!inserted.isEmpty()) return inserted.getFirst();
        return jdbc.query("""
                SELECT id,points FROM loyalty_transactions
                WHERE account_id=? AND transaction_type=? AND source_type=? AND source_id=?
                """, (rs, row) -> new PostedTransaction(rs.getObject(1, UUID.class),
                        rs.getLong(2), false), accountId, type, sourceType, sourceId).stream()
                .findFirst().orElseThrow(() -> new IllegalStateException(
                        "Loyalty transaction conflict could not be resolved"));
    }

    private Accrual snapshot(UUID orderId, boolean lock) {
        return jdbc.query("SELECT * FROM order_loyalty_accruals WHERE order_id=?"
                        + (lock ? " FOR UPDATE" : ""), this::accrual, orderId).stream()
                .findFirst().orElse(null);
    }

    private void synchronizeSummary(UUID accountId) {
        jdbc.update("""
                UPDATE customer_loyalty_accounts account SET
                  points_balance=balance.points_balance,
                  lifetime_points_earned=balance.lifetime_points_earned,
                  lifetime_points_redeemed=balance.lifetime_points_redeemed,
                  updated_at=now(),version=account.version+1
                FROM loyalty_account_balances balance
                WHERE account.id=balance.account_id AND account.id=?
                """, accountId);
    }

    private void record(Order order, UUID actorUserId, String action) {
        audit.record(AuditCommand.of(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), actorUserId, action, "ORDER", order.getId()));
    }

    private EarnRule earnRule(ResultSet rs, int row) throws SQLException {
        return new EarnRule(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getInt("rule_version"), rs.getBigDecimal("points_per_sar"));
    }

    private Accrual accrual(ResultSet rs, int row) throws SQLException {
        return new Accrual(rs.getObject("id", UUID.class), rs.getLong("points"),
                rs.getLong("reversed_points"), rs.getBigDecimal("eligible_amount"),
                rs.getString("status"), instant(rs, "expires_at"),
                rs.getObject("awarded_transaction_id", UUID.class));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime dbTime(Instant value) {
        return value == null ? null : OffsetDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    private record EarnRule(UUID id, String code, int version, BigDecimal pointsPerSar) { }
    private record Accrual(UUID id, long points, long reversedPoints,
            BigDecimal eligibleAmount, String status, Instant expiresAt,
            UUID awardedTransactionId) { }
    private record PostedTransaction(UUID id, long points, boolean inserted) { }
}
