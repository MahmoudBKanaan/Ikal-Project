package com.ikal.ops.complaint.repository;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcCustomerComplaintReadRepository implements CustomerComplaintReadRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcCustomerComplaintReadRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerComplaintSummary> findByCustomerId(
            UUID customerId, PaginationRequest pagination) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(pagination, "pagination is required");
        if (!complaintsTableExists()) {
            return PageResponse.emptyPage(pagination);
        }
        Long total = jdbcTemplate.queryForObject("""
                SELECT count(*) FROM complaints
                WHERE customer_id = ? AND deleted_at IS NULL
                """, Long.class, customerId);
        List<CustomerComplaintSummary> complaints = jdbcTemplate.query("""
                SELECT id, order_id, brand_id, category, subject, status, created_at, closed_at
                FROM complaints
                WHERE customer_id = ? AND deleted_at IS NULL
                ORDER BY created_at DESC, id DESC
                LIMIT ? OFFSET ?
                """, (result, row) -> {
                    Timestamp closedAt = result.getTimestamp("closed_at");
                    return new CustomerComplaintSummary(
                            result.getObject("id", UUID.class),
                            result.getObject("order_id", UUID.class),
                            result.getObject("brand_id", UUID.class),
                            result.getString("category"),
                            result.getString("subject"),
                            result.getString("status"),
                            result.getTimestamp("created_at").toInstant(),
                            closedAt == null ? null : closedAt.toInstant());
                }, customerId, pagination.size(), pagination.offset());
        return PageResponse.of(complaints, pagination, total == null ? 0 : total);
    }

    private boolean complaintsTableExists() {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT to_regclass('public.complaints') IS NOT NULL", Boolean.class);
        return Boolean.TRUE.equals(exists);
    }
}
