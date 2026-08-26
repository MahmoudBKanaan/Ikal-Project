package com.ikal.ops.order.service;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.AppliedOffer;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class JdbcOrderOfferSnapshotService implements OrderOfferSnapshotService {
    private final JdbcTemplate jdbc;

    public JdbcOrderOfferSnapshotService(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    @Override
    public void persist(Order order, UUID customerId, List<AppliedOffer> offers) {
        Objects.requireNonNull(order, "order is required");
        Objects.requireNonNull(offers, "offers is required");
        for (AppliedOffer offer : offers) {
            // Serialize limit checks per campaign; the surrounding order transaction makes
            // the snapshot and redemption commit or roll back together.
            jdbc.queryForObject("SELECT id FROM public_offers WHERE id = ? FOR UPDATE",
                    UUID.class, offer.offerId());
            enforceLimits(offer, customerId);
            jdbc.update("""
                    INSERT INTO order_offer_snapshots (
                        order_id, offer_id, offer_code, title_en, title_ar, discount_type,
                        discount_value, discount_amount, priority, combinable,
                        explanation_en, explanation_ar)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, order.getId(), offer.offerId(), offer.code(), offer.titleEn(),
                    offer.titleAr(), offer.discountType(), offer.discountValue(),
                    offer.discountAmount(), offer.priority(), offer.combinable(),
                    offer.explanationEn(), offer.explanationAr());
            jdbc.update("""
                    INSERT INTO offer_redemptions (
                        ikal_company_id, offer_id, customer_id, order_id, discount_amount)
                    VALUES (?, ?, ?, ?, ?)
                    """, order.getIkalCompanyId(), offer.offerId(), customerId,
                    order.getId(), offer.discountAmount());
            List<UUID> coupons = jdbc.query("""
                    SELECT id FROM promotion_coupons
                    WHERE ikal_company_id=? AND promotion_id=? AND upper(code)=upper(?)
                      AND status='ACTIVE' FOR UPDATE
                    """, (result, row) -> result.getObject("id", UUID.class),
                    order.getIkalCompanyId(), offer.offerId(), offer.code());
            if (!coupons.isEmpty()) {
                UUID couponId = coupons.getFirst();
                enforceCouponLimits(couponId, customerId);
                jdbc.update("""
                        INSERT INTO promotion_coupon_redemptions (
                            ikal_company_id,coupon_id,promotion_id,customer_id,order_id,discount_amount)
                        VALUES (?,?,?,?,?,?)
                        """, order.getIkalCompanyId(), couponId, offer.offerId(), customerId,
                        order.getId(), offer.discountAmount());
            }
        }
    }

    private void enforceLimits(AppliedOffer offer, UUID customerId) {
        if (offer.totalRedemptionLimit() != null) {
            Integer used = jdbc.queryForObject("""
                    SELECT count(*) FROM offer_redemptions
                    WHERE offer_id = ? AND status = 'REDEEMED'
                    """, Integer.class, offer.offerId());
            if (used != null && used >= offer.totalRedemptionLimit()) {
                throw new IllegalStateException("Offer redemption limit has been reached");
            }
        }
        if (offer.perCustomerLimit() != null && customerId != null) {
            Integer used = jdbc.queryForObject("""
                    SELECT count(*) FROM offer_redemptions
                    WHERE offer_id = ? AND customer_id = ? AND status = 'REDEEMED'
                    """, Integer.class, offer.offerId(), customerId);
            if (used != null && used >= offer.perCustomerLimit()) {
                throw new IllegalStateException("Customer offer redemption limit has been reached");
            }
        }
    }

    private void enforceCouponLimits(UUID couponId, UUID customerId) {
        Integer available = jdbc.queryForObject("""
                SELECT count(*) FROM promotion_coupons c
                WHERE c.id=? AND c.status='ACTIVE' AND c.starts_at<=now()
                  AND (c.ends_at IS NULL OR c.ends_at>now())
                  AND (SELECT count(*) FROM promotion_coupon_redemptions r
                       WHERE r.coupon_id=c.id AND r.status='REDEEMED') < c.total_redemption_limit
                  AND (? IS NULL OR (SELECT count(*) FROM promotion_coupon_redemptions r
                       WHERE r.coupon_id=c.id AND r.customer_id=? AND r.status='REDEEMED') < c.per_customer_limit)
                """, Integer.class, couponId, customerId, customerId);
        if (available == null || available == 0) {
            throw new IllegalStateException("Coupon redemption limit has been reached");
        }
    }
}
