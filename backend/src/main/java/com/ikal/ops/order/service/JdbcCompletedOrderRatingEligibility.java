package com.ikal.ops.order.service;

import java.util.Objects;
import java.util.Optional;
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
        if (!tableExists("orders")) {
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

    @Override
    @Transactional(readOnly = true)
    public boolean isCompletedOwnedOrderContainingMenuItem(
            UUID orderId, UUID ikalCompanyId, UUID customerId, UUID menuItemId) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        if (!tableExists("orders") || !tableExists("order_items")) {
            return false;
        }
        Boolean eligible = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM orders o
                    INNER JOIN order_items oi
                      ON oi.order_id = o.id
                     AND oi.deleted_at IS NULL
                    WHERE o.id = ?
                      AND o.ikal_company_id = ?
                      AND o.customer_id = ?
                      AND o.status = 'COMPLETED'
                      AND o.deleted_at IS NULL
                      AND oi.menu_item_id = ?
                )
                """, Boolean.class, orderId, ikalCompanyId, customerId, menuItemId);
        return Boolean.TRUE.equals(eligible);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findEligibleCompletedOrderForMenuItem(
            UUID ikalCompanyId, UUID customerId, UUID menuItemId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        if (!tableExists("orders") || !tableExists("order_items") || !tableExists("customer_ratings")) {
            return Optional.empty();
        }
        java.util.List<UUID> orderIds = jdbcTemplate.query("""
                SELECT o.id
                FROM orders o
                INNER JOIN order_items oi
                  ON oi.order_id = o.id
                 AND oi.deleted_at IS NULL
                WHERE o.ikal_company_id = ?
                  AND o.customer_id = ?
                  AND o.status = 'COMPLETED'
                  AND o.deleted_at IS NULL
                  AND oi.menu_item_id = ?
                  AND NOT EXISTS (
                      SELECT 1
                      FROM customer_ratings r
                      WHERE r.customer_id = o.customer_id
                        AND r.order_id = o.id
                        AND r.menu_item_id = oi.menu_item_id
                        AND r.deleted_at IS NULL
                  )
                ORDER BY COALESCE(o.placed_at, o.created_at) DESC, o.id DESC
                LIMIT 1
                """,
                (rs, rowNum) -> rs.getObject("id", UUID.class),
                ikalCompanyId,
                customerId,
                menuItemId);
        return orderIds.stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasCompletedOrderRatingForMenuItem(
            UUID ikalCompanyId, UUID customerId, UUID menuItemId) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        if (!tableExists("orders") || !tableExists("customer_ratings")) {
            return false;
        }
        Boolean rated = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM customer_ratings r
                    INNER JOIN orders o ON o.id = r.order_id
                    WHERE r.customer_id = ?
                      AND r.menu_item_id = ?
                      AND r.deleted_at IS NULL
                      AND o.customer_id = r.customer_id
                      AND o.ikal_company_id = ?
                      AND o.status = 'COMPLETED'
                      AND o.deleted_at IS NULL
                )
                """, Boolean.class, customerId, menuItemId, ikalCompanyId);
        return Boolean.TRUE.equals(rated);
    }

    private boolean tableExists(String table) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT to_regclass(?) IS NOT NULL", Boolean.class, "public." + table);
        return Boolean.TRUE.equals(exists);
    }
}
