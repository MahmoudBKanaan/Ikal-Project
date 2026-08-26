package com.ikal.ops.order.service;

import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class JdbcOfferRedemptionLifecycleService implements OfferRedemptionLifecycleService {
    private final JdbcTemplate jdbc;

    public JdbcOfferRedemptionLifecycleService(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    @Override
    public void reverseForOrder(UUID orderId) {
        jdbc.update("""
                UPDATE offer_redemptions
                SET status = 'REVERSED', reversed_at = now(), updated_at = now(), version = version + 1
                WHERE order_id = ? AND status = 'REDEEMED'
                """, orderId);
    }
}
