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

    private static final String AUDIT_EVENT_SELECT = """
            SELECT ae.id, ae.ikal_company_id, ae.legal_entity_id, ae.brand_id,
                   ae.actor_user_id, ae.action, ae.resource_type, ae.resource_id,
                   ae.ip_address, ae.user_agent, ae.request_id, ae.correlation_id,
                   ae.details_json::text AS details_json, ae.created_at,
                   actor.display_name AS actor_display_name_en,
                   actor.display_name AS actor_display_name_ar,
                   company.name_en AS company_display_name_en,
                   company.name_ar AS company_display_name_ar,
                   legal_entity.legal_name_en AS legal_entity_display_name_en,
                   legal_entity.legal_name_ar AS legal_entity_display_name_ar,
                   brand.name_en AS brand_display_name_en,
                   brand.name_ar AS brand_display_name_ar,
                   CASE UPPER(REPLACE(COALESCE(ae.resource_type, ''), '-', '_'))
                       WHEN 'IKAL_COMPANY' THEN (SELECT value.name_en FROM ikal_companies value WHERE value.id = ae.resource_id)
                       WHEN 'LEGAL_ENTITY' THEN (SELECT value.legal_name_en FROM legal_entities value WHERE value.id = ae.resource_id)
                       WHEN 'BRAND' THEN (SELECT value.name_en FROM brands value WHERE value.id = ae.resource_id)
                       WHEN 'OUTLET' THEN (SELECT value.name_en FROM outlets value WHERE value.id = ae.resource_id)
                       WHEN 'KITCHEN' THEN (SELECT value.name_en FROM kitchens value WHERE value.id = ae.resource_id)
                       WHEN 'USER' THEN (SELECT COALESCE(value.display_name, value.email) FROM app_users value WHERE value.id = ae.resource_id)
                       WHEN 'ROLE' THEN (SELECT value.name_en FROM roles value WHERE value.id = ae.resource_id)
                       WHEN 'ACCESS_SCOPE' THEN (SELECT value.name_en FROM access_scopes value WHERE value.id = ae.resource_id)
                       WHEN 'MENU' THEN (SELECT value.name_en FROM menus value WHERE value.id = ae.resource_id)
                       WHEN 'MENU_CATEGORY' THEN (SELECT value.name_en FROM menu_categories value WHERE value.id = ae.resource_id)
                       WHEN 'MENU_ITEM' THEN (SELECT value.display_name_en FROM menu_items value WHERE value.id = ae.resource_id)
                       WHEN 'EMPLOYEE' THEN (SELECT value.full_name_en FROM employees value WHERE value.id = ae.resource_id)
                       WHEN 'JOB_APPLICATION' THEN (SELECT value.applicant_name FROM job_applications value WHERE value.id = ae.resource_id)
                       WHEN 'COMPLAINT' THEN (SELECT value.subject FROM complaints value WHERE value.id = ae.resource_id)
                       WHEN 'FILE_ASSET' THEN (SELECT value.safe_display_filename FROM file_assets value WHERE value.id = ae.resource_id)
                       WHEN 'PURCHASE_ORDER' THEN (SELECT value.order_number FROM purchase_orders value WHERE value.id = ae.resource_id)
                       ELSE NULL
                   END AS resource_display_name_en,
                   CASE UPPER(REPLACE(COALESCE(ae.resource_type, ''), '-', '_'))
                       WHEN 'IKAL_COMPANY' THEN (SELECT value.name_ar FROM ikal_companies value WHERE value.id = ae.resource_id)
                       WHEN 'LEGAL_ENTITY' THEN (SELECT COALESCE(value.legal_name_ar, value.legal_name_en) FROM legal_entities value WHERE value.id = ae.resource_id)
                       WHEN 'BRAND' THEN (SELECT value.name_ar FROM brands value WHERE value.id = ae.resource_id)
                       WHEN 'OUTLET' THEN (SELECT value.name_ar FROM outlets value WHERE value.id = ae.resource_id)
                       WHEN 'KITCHEN' THEN (SELECT value.name_ar FROM kitchens value WHERE value.id = ae.resource_id)
                       WHEN 'USER' THEN (SELECT COALESCE(value.display_name, value.email) FROM app_users value WHERE value.id = ae.resource_id)
                       WHEN 'ROLE' THEN (SELECT COALESCE(value.name_ar, value.name_en) FROM roles value WHERE value.id = ae.resource_id)
                       WHEN 'ACCESS_SCOPE' THEN (SELECT COALESCE(value.name_ar, value.name_en) FROM access_scopes value WHERE value.id = ae.resource_id)
                       WHEN 'MENU' THEN (SELECT value.name_ar FROM menus value WHERE value.id = ae.resource_id)
                       WHEN 'MENU_CATEGORY' THEN (SELECT value.name_ar FROM menu_categories value WHERE value.id = ae.resource_id)
                       WHEN 'MENU_ITEM' THEN (SELECT value.display_name_ar FROM menu_items value WHERE value.id = ae.resource_id)
                       WHEN 'EMPLOYEE' THEN (SELECT value.full_name_ar FROM employees value WHERE value.id = ae.resource_id)
                       WHEN 'JOB_APPLICATION' THEN (SELECT value.applicant_name FROM job_applications value WHERE value.id = ae.resource_id)
                       WHEN 'COMPLAINT' THEN (SELECT value.subject FROM complaints value WHERE value.id = ae.resource_id)
                       WHEN 'FILE_ASSET' THEN (SELECT value.safe_display_filename FROM file_assets value WHERE value.id = ae.resource_id)
                       WHEN 'PURCHASE_ORDER' THEN (SELECT value.order_number FROM purchase_orders value WHERE value.id = ae.resource_id)
                       ELSE NULL
                   END AS resource_display_name_ar
            FROM audit_events ae
            LEFT JOIN app_users actor ON actor.id = ae.actor_user_id
            LEFT JOIN ikal_companies company ON company.id = ae.ikal_company_id
            LEFT JOIN legal_entities legal_entity ON legal_entity.id = ae.legal_entity_id
            LEFT JOIN brands brand ON brand.id = ae.brand_id
            """;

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
        SqlQuery query = new SqlQuery(AUDIT_EVENT_SELECT + " WHERE 1 = 1\n");
        query.equal("ae.ikal_company_id", request.ikalCompanyId());
        query.equal("ae.legal_entity_id", request.legalEntityId());
        query.equal("ae.brand_id", request.brandId());
        query.equal("ae.actor_user_id", request.actorUserId());
        query.equal("ae.action", request.action());
        query.equal("ae.resource_type", request.resourceType());
        query.equal("ae.resource_id", request.resourceId());
        query.equal("ae.request_id", request.requestId());
        query.equal("ae.correlation_id", request.correlationId());
        query.from("ae.created_at", request.createdFrom());
        query.to("ae.created_at", request.createdTo());
        query.orderAndPage("ae.created_at DESC", request.limit(), request.offset());

        return jdbcTemplate.query(query.sql(), this::mapAuditEvent, query.args());
    }

    public Optional<AuditEventResponse> getAuditEvent(UUID id) {
        CurrentUser user = currentUserResolver.currentUser();
        permissionService.require(user, "audit.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
        List<AuditEventResponse> events = jdbcTemplate.query(
                AUDIT_EVENT_SELECT + " WHERE ae.id = ? AND ae.ikal_company_id = ?",
                this::mapAuditEvent,
                id,
                user.ikalCompanyId());
        return events.stream().findFirst();
    }

    public List<SecurityEventResponse> searchSecurityEvents(SecurityEventSearchRequest request) {
        CurrentUser user = currentUserResolver.currentUser();
        request = authorizeSecurityRequest(request, user);
        SqlQuery query = new SqlQuery("""
                SELECT se.id, se.ikal_company_id, se.actor_user_id, se.event_type, se.risk_level,
                       se.ip_address, se.user_agent, se.request_id,
                       se.details_json::text AS details_json, se.created_at, se.resolved_at,
                       se.resolved_by, se.resolution_reason,
                       actor.display_name AS actor_display_name,
                       actor.email AS actor_email,
                       resolver.display_name AS resolver_display_name,
                       resolver.email AS resolver_email
                FROM security_events se
                LEFT JOIN app_users actor
                  ON actor.id = se.actor_user_id
                 AND actor.ikal_company_id = se.ikal_company_id
                LEFT JOIN app_users resolver
                  ON resolver.id = se.resolved_by
                 AND resolver.ikal_company_id = se.ikal_company_id
                WHERE 1 = 1
                """);
        query.equal("se.ikal_company_id", request.ikalCompanyId());
        query.equal("se.actor_user_id", request.actorUserId());
        query.equalIgnoreCase("se.event_type", request.eventType());
        query.equalIgnoreCase("se.risk_level", request.riskLevel());
        query.equal("se.request_id", request.requestId());
        if (request.unresolvedOnly() || "OPEN".equals(request.status())) {
            query.isNull("se.resolved_at");
        } else if ("RESOLVED".equals(request.status())) {
            query.isNotNull("se.resolved_at");
        }
        query.from("se.created_at", request.createdFrom());
        query.to("se.created_at", request.createdTo());
        query.orderAndPage("se.created_at DESC", request.limit(), request.offset());

        return jdbcTemplate.query(query.sql(), this::mapSecurityEvent, query.args());
    }

    public Optional<SecurityEventResponse> getSecurityEvent(UUID id) {
        CurrentUser user = currentUserResolver.currentUser();
        permissionService.require(
                user, "audit.security.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
        return jdbcTemplate.query(
                        """
                        SELECT se.id, se.ikal_company_id, se.actor_user_id, se.event_type,
                               se.risk_level, se.ip_address, se.user_agent, se.request_id,
                               se.details_json::text AS details_json, se.created_at, se.resolved_at,
                               se.resolved_by, se.resolution_reason,
                               actor.display_name AS actor_display_name,
                               actor.email AS actor_email,
                               resolver.display_name AS resolver_display_name,
                               resolver.email AS resolver_email
                        FROM security_events se
                        LEFT JOIN app_users actor
                          ON actor.id = se.actor_user_id
                         AND actor.ikal_company_id = se.ikal_company_id
                        LEFT JOIN app_users resolver
                          ON resolver.id = se.resolved_by
                         AND resolver.ikal_company_id = se.ikal_company_id
                        WHERE se.id = ? AND se.ikal_company_id = ?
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
                instant(resultSet, "created_at"),
                resultSet.getString("actor_display_name_en"),
                resultSet.getString("actor_display_name_ar"),
                resultSet.getString("company_display_name_en"),
                resultSet.getString("company_display_name_ar"),
                resultSet.getString("legal_entity_display_name_en"),
                resultSet.getString("legal_entity_display_name_ar"),
                resultSet.getString("brand_display_name_en"),
                resultSet.getString("brand_display_name_ar"),
                resultSet.getString("resource_display_name_en"),
                resultSet.getString("resource_display_name_ar"));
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
                resultSet.getString("resolution_reason"),
                resultSet.getString("actor_display_name"),
                resultSet.getString("actor_email"),
                resultSet.getString("resolver_display_name"),
                resultSet.getString("resolver_email"));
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

        private void equalIgnoreCase(String column, String value) {
            if (value != null) {
                sql.append(" AND LOWER(").append(column).append(") = LOWER(?)");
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
