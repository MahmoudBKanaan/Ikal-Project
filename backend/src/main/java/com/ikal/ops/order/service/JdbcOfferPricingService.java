package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.dto.AppliedOffer;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class JdbcOfferPricingService implements OfferPricingService {
    private final JdbcTemplate jdbc;

    public JdbcOfferPricingService(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    @Override
    public List<AppliedOffer> evaluate(
            OrderPricingRequest request, List<ServerPricedOrderItem> items, BigDecimal subtotal) {
        String requestedCode = normalize(request.requestedOfferCode());
        UUID customerId = jdbc.query("""
                SELECT id FROM customers
                WHERE app_user_id = ? AND ikal_company_id = ? AND status = 'ACTIVE'
                  AND deleted_at IS NULL
                """, (result, row) -> result.getObject("id", UUID.class),
                request.user().userId(), request.ikalCompanyId()).stream().findFirst().orElse(null);

        List<Candidate> candidates = jdbc.query("""
                SELECT o.id, COALESCE(c.code, o.code) code, o.title_en, o.title_ar, o.discount_type, o.discount_value,
                       ARRAY(SELECT pmi.menu_item_id FROM promotion_menu_items pmi
                             WHERE pmi.promotion_id=o.id ORDER BY pmi.sort_order) menu_item_ids,
                       o.priority, o.combinable, o.per_customer_limit,
                       o.total_redemption_limit, o.effect_rules->>'maximumDiscount' maximum_discount
                FROM public_offers o
                LEFT JOIN promotion_coupons c ON c.promotion_id = o.id
                  AND upper(c.code) = ? AND c.status = 'ACTIVE'
                  AND c.starts_at <= now() AND (c.ends_at IS NULL OR c.ends_at > now())
                  AND (SELECT count(*) FROM promotion_coupon_redemptions cr
                       WHERE cr.coupon_id = c.id AND cr.status = 'REDEEMED') < c.total_redemption_limit
                  AND (CAST(? AS UUID) IS NULL OR
                       (SELECT count(*) FROM promotion_coupon_redemptions cr
                        WHERE cr.coupon_id = c.id AND cr.customer_id = ? AND cr.status = 'REDEEMED')
                        < c.per_customer_limit)
                WHERE o.ikal_company_id = ? AND o.brand_id = ?
                  AND o.status = 'PUBLISHED' AND o.deleted_at IS NULL
                  AND o.discount_type IS NOT NULL
                  AND o.starts_at <= now() AND (o.ends_at IS NULL OR o.ends_at > now())
                  AND (o.sales_channel_id IS NULL OR o.sales_channel_id = ?)
                  AND (o.conditions->>'orderType' IS NULL OR o.conditions->>'orderType' = ?)
                  AND (
                    o.audience_type = 'ALL_CUSTOMERS'
                    OR (o.audience_type = 'AUTHENTICATED' AND CAST(? AS UUID) IS NOT NULL)
                    OR (o.audience_type = 'NEW_CUSTOMERS' AND CAST(? AS UUID) IS NOT NULL
                        AND NOT EXISTS (SELECT 1 FROM offer_redemptions audience_redemption
                            WHERE audience_redemption.customer_id = ? AND audience_redemption.status = 'REDEEMED'))
                  )
                  AND o.minimum_subtotal <= ?
                  AND (o.automatic_apply = TRUE OR upper(o.code) = ? OR c.id IS NOT NULL)
                  AND (o.total_redemption_limit IS NULL OR
                       (SELECT count(*) FROM offer_redemptions r
                        WHERE r.offer_id = o.id AND r.status = 'REDEEMED') < o.total_redemption_limit)
                  AND (CAST(? AS UUID) IS NULL OR o.per_customer_limit IS NULL OR
                       (SELECT count(*) FROM offer_redemptions r
                        WHERE r.offer_id = o.id AND r.customer_id = ? AND r.status = 'REDEEMED')
                         < o.per_customer_limit)
                ORDER BY o.priority ASC, o.id ASC
                """, (result, row) -> new Candidate(
                        result.getObject("id", UUID.class), result.getString("code"),
                        result.getString("title_en"), result.getString("title_ar"),
                        result.getString("discount_type"), result.getBigDecimal("discount_value"),
                        uuidList(result.getArray("menu_item_ids")), result.getInt("priority"),
                        result.getBoolean("combinable"),
                        (Integer) result.getObject("per_customer_limit"),
                        (Integer) result.getObject("total_redemption_limit"),
                        result.getBigDecimal("maximum_discount")),
                requestedCode == null ? "" : requestedCode, customerId, customerId,
                request.ikalCompanyId(), request.command().brandId(),
                request.command().salesChannelId(), request.command().orderType().name(),
                customerId, customerId, customerId, subtotal,
                requestedCode == null ? "" : requestedCode, customerId, customerId);

        if (requestedCode != null && candidates.stream()
                .noneMatch(value -> value.code().equalsIgnoreCase(requestedCode))) {
            throw new IllegalArgumentException("Selected offer is unavailable or not eligible");
        }

        List<AppliedOffer> applied = new ArrayList<>();
        BigDecimal remaining = MoneyValues.normalize(subtotal);
        boolean stackingOpen = true;
        for (Candidate candidate : candidates) {
            boolean explicitlyRequested = requestedCode != null
                    && candidate.code().equalsIgnoreCase(requestedCode);
            if (!stackingOpen && !explicitlyRequested) continue;
            if (!applied.isEmpty() && (!candidate.combinable()
                    || applied.stream().anyMatch(value -> !value.combinable()))) {
                if (explicitlyRequested) {
                    throw new IllegalArgumentException("Selected offer cannot be combined with another offer");
                }
                continue;
            }
            BigDecimal amount = OfferDiscountCalculator.calculate(candidate.type(),
                    candidate.value(), candidate.menuItemIds(), request.command().items(),
                    items, remaining);
            if (candidate.maximumDiscount() != null) {
                amount = amount.min(candidate.maximumDiscount());
            }
            if (amount.signum() <= 0) {
                if (explicitlyRequested) throw new IllegalArgumentException("Selected offer does not apply to this cart");
                continue;
            }
            amount = MoneyValues.normalize(amount.min(remaining));
            String explanationEn = explanation(candidate, amount, false);
            String explanationAr = explanation(candidate, amount, true);
            applied.add(new AppliedOffer(candidate.id(), candidate.code(), candidate.titleEn(),
                    candidate.titleAr(), candidate.type(), candidate.value(), amount,
                    candidate.priority(), candidate.combinable(), explanationEn, explanationAr,
                    candidate.perCustomerLimit(), candidate.totalRedemptionLimit()));
            remaining = MoneyValues.normalize(remaining.subtract(amount));
            stackingOpen = candidate.combinable() && remaining.signum() > 0;
        }
        return List.copyOf(applied);
    }

    private static String explanation(Candidate value, BigDecimal amount, boolean ar) {
        String title = ar ? value.titleAr() : value.titleEn();
        return ar ? "تم تطبيق " + title + " بخصم " + amount.toPlainString()
                : "Applied " + title + " for a " + amount.toPlainString() + " discount";
    }

    private static String normalize(String code) {
        if (code == null || code.isBlank()) return null;
        String value = code.trim().toUpperCase(Locale.ROOT);
        if (value.length() > 80 || !value.matches("[A-Z0-9_-]+")) {
            throw new IllegalArgumentException("offerCode is invalid");
        }
        return value;
    }

    private static List<UUID> uuidList(java.sql.Array array) throws java.sql.SQLException {
        if (array == null) return List.of();
        Object[] values = (Object[]) array.getArray();
        List<UUID> result = new ArrayList<>(values.length);
        for (Object value : values) result.add((UUID) value);
        return List.copyOf(result);
    }

    private record Candidate(UUID id, String code, String titleEn, String titleAr, String type,
            BigDecimal value, List<UUID> menuItemIds, int priority, boolean combinable,
            Integer perCustomerLimit, Integer totalRedemptionLimit,
            BigDecimal maximumDiscount) { }
}
