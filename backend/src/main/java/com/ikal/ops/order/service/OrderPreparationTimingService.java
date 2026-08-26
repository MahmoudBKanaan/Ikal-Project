package com.ikal.ops.order.service;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Resolves and snapshots the longest menu-item duration when preparation starts. */
@Service
public class OrderPreparationTimingService {
    private final JdbcTemplate jdbc;

    public OrderPreparationTimingService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public int longestPreparationMinutes(UUID orderId) {
        Integer value = jdbc.queryForObject("""
                SELECT COALESCE(MAX(menu_item.estimated_prep_minutes),0)
                FROM order_items order_item
                JOIN menu_items menu_item ON menu_item.id=order_item.menu_item_id
                  AND menu_item.deleted_at IS NULL
                WHERE order_item.order_id=? AND order_item.deleted_at IS NULL
                """, Integer.class, orderId);
        return value == null ? 0 : value;
    }
}
