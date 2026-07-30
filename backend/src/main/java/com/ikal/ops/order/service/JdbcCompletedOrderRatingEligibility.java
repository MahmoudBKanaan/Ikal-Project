package com.ikal.ops.order.service;

import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Minimal eligibility adapter until the Order repository is implemented in the later order tasks.
 */
@Service
public class JdbcCompletedOrderRatingEligibility implements CompletedOrderRatingEligibility {
    private final JdbcTemplate jdbcTemplate;

    public JdbcCompletedOrderRatingEligibility(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCompletedOrderOwnedBy(
            UUID orderId, UUID ikalCompanyId, UUID customerId) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Boolean orderTableExists = jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class);
        if (!Boolean.TRUE.equals(orderTableExists)) {
            return false;
        }
        Boolean eligible = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM orders
                    WHERE id = ? AND ikal_company_id = ? AND customer_id = ?
                      AND status = 'COMPLETED' AND deleted_at IS NULL
                )
                """, Boolean.class, orderId, ikalCompanyId, customerId);
        return Boolean.TRUE.equals(eligible);
    }
}
