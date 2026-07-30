package com.ikal.ops.order.service;

import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** JDBC ownership adapter used until the full order aggregate is implemented. */
@Service
public class JdbcCustomerOrderComplaintEligibility
        implements CustomerOrderComplaintEligibility {
    private final JdbcTemplate jdbcTemplate;

    public JdbcCustomerOrderComplaintEligibility(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOrderOwnedByCustomerAndBrand(
            UUID orderId, UUID ikalCompanyId, UUID customerId, UUID brandId) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Boolean tableExists = jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class);
        if (!Boolean.TRUE.equals(tableExists)) {
            return false;
        }
        Boolean owned = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM orders
                    WHERE id = ? AND ikal_company_id = ?
                      AND customer_id = ? AND brand_id = ?
                      AND deleted_at IS NULL
                )
                """, Boolean.class, orderId, ikalCompanyId, customerId, brandId);
        return Boolean.TRUE.equals(owned);
    }
}
