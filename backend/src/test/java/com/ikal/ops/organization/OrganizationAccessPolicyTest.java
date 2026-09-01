package com.ikal.ops.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.UserPermissionQueryService;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class OrganizationAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void companyReadRequiresOrganizationCompanyReadAtIkalCompanyScope() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("organization.company.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        PermissionService service = service();
        RequiredScope companyScope = RequiredScope.ikalCompany(companyId);

        assertThat(service.hasPermission(user, "organization.company.read", companyScope)).isTrue();

        service.require(user, "organization.company.read", companyScope);

        verify(auditService, never()).recordPermissionDenied(user, "organization.company.read", companyScope);
    }

    @Test
    void companyManageAllowsSystemAdminWithinCurrentIkalCompany() {
        UUID companyId = UUID.randomUUID();
        CurrentUser systemAdmin = user(
                companyId,
                Set.of("system.admin", "organization.company.manage"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        PermissionService service = service();

        assertThat(service.hasPermission(
                        systemAdmin,
                        "organization.company.manage",
                        RequiredScope.ikalCompany(companyId)))
                .isTrue();
    }

    @Test
    void companyManageDeniesCeoAcrossCompanyTenantBoundary() {
        UUID userCompanyId = UUID.randomUUID();
        UUID requestedCompanyId = UUID.randomUUID();
        CurrentUser ceo = user(
                userCompanyId,
                Set.of("ikal.ceo", "organization.company.manage"),
                Set.of());
        PermissionService service = service();

        assertThat(service.hasPermission(
                        ceo,
                        "organization.company.manage",
                        RequiredScope.ikalCompany(requestedCompanyId)))
                .isFalse();
    }

    @Test
    void companyManageDeniesSameCompanyUserWithoutManagePermission() {
        UUID companyId = UUID.randomUUID();
        CurrentUser reader = user(companyId, Set.of("organization.company.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
        PermissionService service = service();
        RequiredScope companyScope = RequiredScope.ikalCompany(companyId);

        assertThatThrownBy(() -> service.require(reader, "organization.company.manage", companyScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: organization.company.manage");

        verify(auditService).recordPermissionDenied(reader, "organization.company.manage", companyScope);
    }

    @Test
    void departmentReadAllowsLegalEntityScope() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = userWithScope(
                Set.of("organization.department.read"),
                ScopeType.LEGAL_ENTITY,
                legalEntityId);
        PermissionService service = service();

        assertThat(service.hasPermission(
                        user,
                        "organization.department.read",
                        RequiredScope.legalEntity(legalEntityId)))
                .isTrue();
    }

    @Test
    void departmentReadAllowsBrandScope() {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = userWithScope(
                Set.of("organization.department.read"),
                ScopeType.BRAND,
                brandId);
        PermissionService service = service();

        assertThat(service.hasPermission(
                        user,
                        "organization.department.read",
                        RequiredScope.brand(brandId)))
                .isTrue();
    }

    @Test
    void departmentManageDeniesDifferentLegalEntityScope() {
        UUID assignedLegalEntityId = UUID.randomUUID();
        UUID requestedLegalEntityId = UUID.randomUUID();
        CurrentUser user = userWithScope(
                Set.of("organization.department.manage"),
                ScopeType.LEGAL_ENTITY,
                assignedLegalEntityId);
        PermissionService service = service();
        RequiredScope requestedScope = RequiredScope.legalEntity(requestedLegalEntityId);

        assertThatThrownBy(() -> service.require(user, "organization.department.manage", requestedScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: organization.department.manage");

        verify(auditService).recordPermissionDenied(user, "organization.department.manage", requestedScope);
    }

    @Test
    void costCenterReadRequiresAccountingCostCenterPermissionAtLegalEntityScope() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = userWithScope(
                Set.of("accounting.cost_center.read"),
                ScopeType.LEGAL_ENTITY,
                legalEntityId);
        PermissionService service = service();

        assertThat(service.hasPermission(
                        user,
                        "accounting.cost_center.read",
                        RequiredScope.legalEntity(legalEntityId)))
                .isTrue();
    }

    @Test
    void costCenterManageDeniesBrandOnlyScopeWhenLegalEntityScopeIsRequired() {
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = userWithScope(
                Set.of("accounting.cost_center.manage"),
                ScopeType.BRAND,
                brandId);
        PermissionService service = service();
        RequiredScope legalEntityScope = RequiredScope.legalEntity(legalEntityId);

        assertThatThrownBy(() -> service.require(user, "accounting.cost_center.manage", legalEntityScope))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: accounting.cost_center.manage");

        verify(auditService).recordPermissionDenied(user, "accounting.cost_center.manage", legalEntityScope);
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser userWithScope(Set<String> permissions, ScopeType scopeType, UUID scopeId) {
        return user(
                UUID.randomUUID(),
                permissions,
                Set.of(ResolvedScope.of(scopeType, scopeId)));
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "oidc-subject", permissions, scopes);
    }
}
