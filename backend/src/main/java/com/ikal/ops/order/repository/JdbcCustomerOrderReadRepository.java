package com.ikal.ops.order.repository;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.dto.CustomerOrderSummary;
import com.ikal.ops.order.dto.CustomerOrderSearchQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcCustomerOrderReadRepository implements CustomerOrderReadRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcCustomerOrderReadRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerOrderSummary> searchByCustomerId(
            UUID ikalCompanyId, UUID customerId, CustomerOrderSearchQuery query) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(query, "query is required");
        PaginationRequest pagination = query.pagination();
        if (!ordersTableExists()) {
            return PageResponse.emptyPage(pagination);
        }
        StringBuilder where = new StringBuilder(
                " WHERE ikal_company_id = ? AND customer_id = ? AND deleted_at IS NULL");
        List<Object> parameters = new ArrayList<>();
        parameters.add(ikalCompanyId);
        parameters.add(customerId);
        append(where, parameters, "brand_id = ?", query.brandId());
        append(where, parameters, "status = ?",
                query.status() == null ? null : query.status().name());
        append(where, parameters, "order_type = ?",
                query.orderType() == null ? null : query.orderType().name());
        append(where, parameters, "placed_at >= ?", query.placedFrom());
        append(where, parameters, "placed_at <= ?", query.placedTo());

        Long total = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM orders" + where, Long.class, parameters.toArray());
        List<Object> pageParameters = new ArrayList<>(parameters);
        pageParameters.add(pagination.size());
        pageParameters.add(pagination.offset());
        String pageSql = """
                SELECT id, brand_id, outlet_id, order_type, status,
                       grand_total, currency, placed_at
                FROM orders
                """ + where + "\nORDER BY placed_at DESC NULLS LAST, created_at DESC, id DESC\n" + """
                LIMIT ? OFFSET ?
                """;
        List<CustomerOrderSummary> orders = jdbcTemplate.query(pageSql, (result, row) -> new CustomerOrderSummary(
                        result.getObject("id", UUID.class),
                        result.getObject("brand_id", UUID.class),
                        result.getObject("outlet_id", UUID.class),
                        result.getString("order_type"),
                        result.getString("status"),
                        result.getBigDecimal("grand_total"),
                        result.getString("currency"),
                        result.getTimestamp("placed_at") == null
                                ? null : result.getTimestamp("placed_at").toInstant()),
                pageParameters.toArray());
        return PageResponse.of(orders, pagination, total == null ? 0 : total);
    }

    private static void append(
            StringBuilder where, List<Object> parameters, String predicate, Object value) {
        if (value != null) {
            where.append(" AND ").append(predicate);
            parameters.add(value);
        }
    }

    private boolean ordersTableExists() {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.orders') IS NOT NULL", Boolean.class);
        return Boolean.TRUE.equals(exists);
    }
}
