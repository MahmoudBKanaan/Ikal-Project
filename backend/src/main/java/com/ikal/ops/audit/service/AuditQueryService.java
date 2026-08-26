package com.ikal.ops.audit.service;

import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.domain.AuditDetailsMasker;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditQueryService {

    private final JdbcTemplate jdbcTemplate;
    private final PermissionService permissionService;
    private final CurrentUserResolver currentUserResolver;

    public AuditQueryService(
            JdbcTemplate jdbcTemplate,
            PermissionService permissionService,
            CurrentUserResolver currentUserResolver) {
        this.jdbcTemplate = jdbcTemplate;
        this.permissionService = permissionService;
        this.currentUserResolver = currentUserResolver;
    }

    public List<AuditEventResponse> searchAuditEvents(AuditSearchRequest request) {
        CurrentUser user = currentUserResolver.currentUser();
        request = authorizeAuditRequest(request, user);
        SqlQuery query = new SqlQuery("""
                SELECT id, ikal_company_id, legal_entity_id, brand_id, actor_user_id, action, resource_type, resource_id,
                       ip_address, user_agent, request_id, correlation_id,
                       details_json::text AS details_json, created_at
                FROM audit_events
                WHERE 1 = 1
                """);
        query.equal("ikal_company_id", request.ikalCompanyId());
        query.equal("legal_entity_id", request.legalEntityId());
        query.equal("brand_id", request.brandId());
        query.equal("actor_user_id", request.actorUserId());
        query.equal("action", request.action());
        query.equal("resource_type", request.resourceType());
        query.equal("resource_id", request.resourceId());
        query.equal("request_id", request.requestId());
        query.equal("correlation_id", request.correlationId());
        query.from("created_at", request.createdFrom());
        query.to("created_at", request.createdTo());
        query.orderAndPage("created_at DESC", request.limit(), request.offset());

        return jdbcTemplate.query(query.sql(), this::mapAuditEvent, query.args());
    }

    public Optional<AuditEventResponse> getAuditEvent(UUID id) {
        CurrentUser user = currentUserResolver.currentUser();
        permissionService.require(user, "audit.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
        List<AuditEventResponse> events = jdbcTemplate.query(
                """
                SELECT id, ikal_company_id, legal_entity_id, brand_id, actor_user_id, action, resource_type, resource_id,
                       ip_address, user_agent, request_id, correlation_id,
                       details_json::text AS details_json, created_at
                FROM audit_events
                WHERE id = ? AND ikal_company_id = ?
                """,
                this::mapAuditEvent,
                id,
                user.ikalCompanyId());
        return events.stream().findFirst();
    }

    public List<SecurityEventResponse> searchSecurityEvents(SecurityEventSearchRequest request) {
        CurrentUser user = currentUserResolver.currentUser();
        request = authorizeSecurityRequest(request, user);
        SqlQuery query = new SqlQuery("""
                SELECT id, ikal_company_id, actor_user_id, event_type, risk_level, ip_address, user_agent,
                       request_id, details_json::text AS details_json, created_at, resolved_at, resolved_by,
                       resolution_reason
                FROM security_events
                WHERE 1 = 1
                """);
        query.equal("ikal_company_id", request.ikalCompanyId());
        query.equal("actor_user_id", request.actorUserId());
        query.equal("event_type", request.eventType());
        query.equal("risk_level", request.riskLevel());
        query.equal("request_id", request.requestId());
        if (request.unresolvedOnly() || "OPEN".equals(request.status())) {
            query.isNull("resolved_at");
        } else if ("RESOLVED".equals(request.status())) {
            query.isNotNull("resolved_at");
        }
        query.from("created_at", request.createdFrom());
        query.to("created_at", request.createdTo());
        query.orderAndPage("created_at DESC", request.limit(), request.offset());

        return jdbcTemplate.query(query.sql(), this::mapSecurityEvent, query.args());
    }

    public Optional<SecurityEventResponse> getSecurityEvent(UUID id) {
        CurrentUser user = currentUserResolver.currentUser();
        permissionService.require(
                user, "audit.security.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
        return jdbcTemplate.query(
                        """
                        SELECT id, ikal_company_id, actor_user_id, event_type, risk_level,
                               ip_address, user_agent, request_id,
                               details_json::text AS details_json, created_at, resolved_at, resolved_by,
                               resolution_reason
                        FROM security_events
                        WHERE id = ? AND ikal_company_id = ?
                        """,
                        this::mapSecurityEvent,
                        id,
                        user.ikalCompanyId())
                .stream()
                .findFirst();
    }

    private AuditSearchRequest authorizeAuditRequest(AuditSearchRequest request, CurrentUser user) {
        UUID requestedCompanyId = request.ikalCompanyId() == null ? user.ikalCompanyId() : request.ikalCompanyId();
        permissionService.require(user, "audit.read", RequiredScope.ikalCompany(requestedCompanyId));
        if (request.legalEntityId() != null) {
            permissionService.require(user, "audit.read", RequiredScope.legalEntity(request.legalEntityId()));
        }
        if (request.brandId() != null) {
            permissionService.require(user, "audit.read", RequiredScope.brand(request.brandId()));
        }
        return new AuditSearchRequest(
                user.ikalCompanyId(), request.legalEntityId(), request.brandId(), request.actorUserId(),
                request.action(), request.resourceType(), request.resourceId(), request.requestId(),
                request.correlationId(), request.createdFrom(), request.createdTo(),
                request.limit(), request.offset());
    }

    private SecurityEventSearchRequest authorizeSecurityRequest(
            SecurityEventSearchRequest request, CurrentUser user) {
        UUID requestedCompanyId = request.ikalCompanyId() == null ? user.ikalCompanyId() : request.ikalCompanyId();
        permissionService.require(
                user, "audit.security.read", RequiredScope.ikalCompany(requestedCompanyId));
        return new SecurityEventSearchRequest(
                user.ikalCompanyId(), request.actorUserId(), request.eventType(), request.riskLevel(),
                request.status(), request.requestId(), request.unresolvedOnly(), request.createdFrom(),
                request.createdTo(), request.limit(), request.offset());
    }

    private AuditEventResponse mapAuditEvent(ResultSet resultSet, int rowNumber) throws SQLException {
        return new AuditEventResponse(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("ikal_company_id", UUID.class),
                resultSet.getObject("legal_entity_id", UUID.class),
                resultSet.getObject("brand_id", UUID.class),
                resultSet.getObject("actor_user_id", UUID.class),
                resultSet.getString("action"),
                resultSet.getString("resource_type"),
                resultSet.getObject("resource_id", UUID.class),
                resultSet.getString("ip_address"),
                resultSet.getString("user_agent"),
                resultSet.getObject("request_id", UUID.class),
                resultSet.getString("correlation_id"),
                AuditDetailsMasker.mask(resultSet.getString("details_json")),
                instant(resultSet, "created_at"));
    }

    private SecurityEventResponse mapSecurityEvent(ResultSet resultSet, int rowNumber) throws SQLException {
        return new SecurityEventResponse(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("ikal_company_id", UUID.class),
                resultSet.getObject("actor_user_id", UUID.class),
                resultSet.getString("event_type"),
                resultSet.getString("risk_level"),
                resultSet.getString("ip_address"),
                resultSet.getString("user_agent"),
                resultSet.getObject("request_id", UUID.class),
                resultSet.getString("details_json"),
                instant(resultSet, "created_at"),
                instant(resultSet, "resolved_at"),
                resultSet.getObject("resolved_by", UUID.class),
                resultSet.getString("resolution_reason"));
    }

    private static Instant instant(ResultSet resultSet, String columnName) throws SQLException {
        Timestamp timestamp = resultSet.getTimestamp(columnName);
        return timestamp == null ? null : timestamp.toInstant();
    }

    private static final class SqlQuery {

        private final StringBuilder sql;
        private final List<Object> args = new ArrayList<>();

        private SqlQuery(String sql) {
            this.sql = new StringBuilder(sql);
        }

        private void equal(String column, Object value) {
            if (value != null) {
                sql.append(" AND ").append(column).append(" = ?");
                args.add(value);
            }
        }

        private void from(String column, Instant value) {
            if (value != null) {
                sql.append(" AND ").append(column).append(" >= ?");
                args.add(Timestamp.from(value));
            }
        }

        private void to(String column, Instant value) {
            if (value != null) {
                sql.append(" AND ").append(column).append(" <= ?");
                args.add(Timestamp.from(value));
            }
        }

        private void isNull(String column) {
            sql.append(" AND ").append(column).append(" IS NULL");
        }

        private void isNotNull(String column) {
            sql.append(" AND ").append(column).append(" IS NOT NULL");
        }

        private void orderAndPage(String orderBy, int limit, int offset) {
            sql.append(" ORDER BY ").append(orderBy).append(" LIMIT ? OFFSET ?");
            args.add(limit);
            args.add(offset);
        }

        private String sql() {
            return sql.toString();
        }

        private Object[] args() {
            return args.toArray();
        }
    }
}
