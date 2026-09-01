package com.ikal.ops.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class AuditQueryServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private PermissionService permissionService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @Test
    void filtersAuditEventsByEverySkbSupportedDimensionUsingBoundParameters() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        String correlationId = "provider-chain-42";
        Instant from = Instant.parse("2026-06-01T00:00:00Z");
        Instant to = Instant.parse("2026-06-30T23:59:59Z");
        AuditSearchRequest request = new AuditSearchRequest(
                companyId, legalEntityId, brandId, actorUserId,
                "audit.bulk_export", "BULK_EXPORT", resourceId, requestId,
                correlationId, from, to, 25, 50);
        CurrentUser user = user(companyId, legalEntityId, brandId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(jdbcTemplate.query(
                        anyString(),
                        org.mockito.ArgumentMatchers.<RowMapper<AuditEventResponse>>any(),
                        any(Object[].class)))
                .thenReturn(List.of());

        new AuditQueryService(jdbcTemplate, permissionService, currentUserResolver).searchAuditEvents(request);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbcTemplate).query(
                sql.capture(),
                org.mockito.ArgumentMatchers.<RowMapper<AuditEventResponse>>any(),
                arguments.capture());
        assertThat(sql.getValue())
                .contains("ikal_company_id = ?")
                .contains("legal_entity_id = ?")
                .contains("brand_id = ?")
                .contains("actor_user_id = ?")
                .contains("action = ?")
                .contains("resource_type = ?")
                .contains("correlation_id = ?")
                .contains("created_at >= ?")
                .contains("created_at <= ?")
                .contains("ORDER BY ae.created_at DESC LIMIT ? OFFSET ?")
                .contains("actor_display_name_en")
                .contains("resource_display_name_en")
                .contains("LEFT JOIN app_users actor")
                .contains("LEFT JOIN ikal_companies company");
        assertThat(arguments.getValue()).containsExactly(
                companyId,
                legalEntityId,
                brandId,
                actorUserId,
                "audit.bulk_export",
                "BULK_EXPORT",
                resourceId,
                requestId,
                correlationId,
                Timestamp.from(from),
                Timestamp.from(to),
                25,
                50);
        verify(permissionService).require(user, "audit.read", RequiredScope.ikalCompany(companyId));
        verify(permissionService).require(user, "audit.read", RequiredScope.legalEntity(legalEntityId));
        verify(permissionService).require(user, "audit.read", RequiredScope.brand(brandId));
    }

    @Test
    void filtersSecurityEventsByRiskStatusActorAndInclusiveDateRange() {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        Instant from = Instant.parse("2026-06-01T00:00:00Z");
        Instant to = Instant.parse("2026-06-30T23:59:59Z");
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(
                companyId, actorUserId, "AUTH.LOGIN.FAILED", "HIGH", "RESOLVED", null, false,
                from, to, 20, 40);
        CurrentUser user = user(companyId, null, null);
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(jdbcTemplate.query(
                        anyString(),
                        org.mockito.ArgumentMatchers.<RowMapper<SecurityEventResponse>>any(),
                        any(Object[].class)))
                .thenReturn(List.of());

        new AuditQueryService(jdbcTemplate, permissionService, currentUserResolver)
                .searchSecurityEvents(request);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbcTemplate).query(
                sql.capture(),
                org.mockito.ArgumentMatchers.<RowMapper<SecurityEventResponse>>any(),
                arguments.capture());
        assertThat(sql.getValue())
                .contains("LEFT JOIN app_users actor")
                .contains("LEFT JOIN app_users resolver")
                .contains("se.actor_user_id = ?")
                .contains("LOWER(se.event_type) = LOWER(?)")
                .contains("LOWER(se.risk_level) = LOWER(?)")
                .contains("se.resolved_at IS NOT NULL")
                .contains("se.created_at >= ?")
                .contains("se.created_at <= ?");
        assertThat(arguments.getValue()).containsExactly(
                companyId, actorUserId, "AUTH.LOGIN.FAILED", "HIGH",
                Timestamp.from(from), Timestamp.from(to), 20, 40);
        verify(permissionService).require(
                user, "audit.security.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void rejectsCrossTenantAuditQueryBeforeDatabaseAccess() {
        UUID userCompanyId = UUID.randomUUID();
        UUID requestedCompanyId = UUID.randomUUID();
        CurrentUser user = user(userCompanyId, null, null);
        RequiredScope requestedScope = RequiredScope.ikalCompany(requestedCompanyId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        doThrow(new AccessDeniedException("Missing permission: audit.read"))
                .when(permissionService).require(user, "audit.read", requestedScope);
        AuditSearchRequest request = new AuditSearchRequest(
                requestedCompanyId, null, null, null, null, null, null, null,
                null, null, null, null);

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        new AuditQueryService(jdbcTemplate, permissionService, currentUserResolver)
                                .searchAuditEvents(request))
                .isInstanceOf(AccessDeniedException.class);

        verify(jdbcTemplate, never()).query(anyString(),
                org.mockito.ArgumentMatchers.<RowMapper<AuditEventResponse>>any(), any(Object[].class));
    }

    @Test
    void securityEventQueryUsesAuthenticatedCompanyWhenFilterIsOmitted() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, null, null);
        when(currentUserResolver.currentUser()).thenReturn(user);
        when(jdbcTemplate.query(
                        anyString(),
                        org.mockito.ArgumentMatchers.<RowMapper<SecurityEventResponse>>any(),
                        any(Object[].class)))
                .thenReturn(List.of());
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(
                null, null, null, null, null, null, false,
                null, null, 50, 0);

        new AuditQueryService(jdbcTemplate, permissionService, currentUserResolver)
                .searchSecurityEvents(request);

        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbcTemplate).query(
                anyString(),
                org.mockito.ArgumentMatchers.<RowMapper<SecurityEventResponse>>any(),
                arguments.capture());
        assertThat(arguments.getValue()).containsExactly(companyId, 50, 0);
        verify(permissionService).require(
                user, "audit.security.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void rejectsCrossTenantSecurityEventQueryBeforeDatabaseAccess() {
        UUID userCompanyId = UUID.randomUUID();
        UUID requestedCompanyId = UUID.randomUUID();
        CurrentUser user = user(userCompanyId, null, null);
        RequiredScope requestedScope = RequiredScope.ikalCompany(requestedCompanyId);
        when(currentUserResolver.currentUser()).thenReturn(user);
        doThrow(new AccessDeniedException("Missing permission: audit.security.read"))
                .when(permissionService).require(user, "audit.security.read", requestedScope);
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(
                requestedCompanyId, null, null, null, null, null, false,
                null, null, null, null);

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        new AuditQueryService(jdbcTemplate, permissionService, currentUserResolver)
                                .searchSecurityEvents(request))
                .isInstanceOf(AccessDeniedException.class);

        verify(jdbcTemplate, never()).query(
                anyString(),
                org.mockito.ArgumentMatchers.<RowMapper<SecurityEventResponse>>any(),
                any(Object[].class));
    }

    private static CurrentUser user(UUID companyId, UUID legalEntityId, UUID brandId) {
        java.util.Set<ResolvedScope> scopes = new java.util.HashSet<>();
        if (legalEntityId != null) scopes.add(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId));
        if (brandId != null) scopes.add(new ResolvedScope(ScopeType.BRAND, brandId));
        return new CurrentUser(
                UUID.randomUUID(), companyId, "audit-user",
                java.util.Set.of("audit.read", "audit.security.read"), scopes);
    }
}
