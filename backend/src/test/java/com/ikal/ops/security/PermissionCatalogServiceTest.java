package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.repository.PermissionRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PermissionCatalogServiceTest {
    @Mock private UserPermissionQueryService queryService;
    @Mock private AuditService auditService;
    @Mock private PermissionRepository permissionRepository;

    private PermissionService service;
    private CurrentUser currentUser;

    @BeforeEach
    void setUp() {
        service = new PermissionService(queryService, auditService, permissionRepository);
        UUID companyId = UUID.randomUUID();
        currentUser = new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("security.permission.read"),
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
    }

    @Test
    void listsActiveDatabasePermissionsInRepositoryCodeOrder() {
        Permission read = permission("brand.read", "brand", "brand", "read", "Read brands", "عرض العلامات");
        Permission manage = permission(
                "security.user.manage", "security", "user", "manage", "Manage users", "إدارة المستخدمين");
        when(permissionRepository.findAllByDeletedAtIsNullOrderByCodeAsc()).thenReturn(List.of(read, manage));

        List<com.ikal.ops.security.dto.PermissionResponse> permissions = service.listPermissions(currentUser);
        assertThat(permissions)
                .extracting(response -> response.code())
                .containsExactly("brand.read", "security.user.manage");
        assertThat(permissions.getFirst().descriptionAr()).isEqualTo("عرض العلامات");
    }

    @Test
    void listsPermissionsByNormalizedDomainAndResource() {
        Permission permission = permission(
                "orders.order.read", "orders", "order", "read", "Read orders", "عرض الطلبات");
        when(permissionRepository.findByDomainAndResourceAndDeletedAtIsNullOrderByCodeAsc("orders", "order"))
                .thenReturn(List.of(permission));

        assertThat(service.listPermissions(currentUser, " ORDERS ", " ORDER "))
                .singleElement()
                .satisfies(response -> {
                    assertThat(response.domain()).isEqualTo("orders");
                    assertThat(response.resource()).isEqualTo("order");
                    assertThat(response.action()).isEqualTo("read");
                });
    }

    @Test
    void rejectsIncompletePermissionFiltersBeforeRepositoryAccess() {
        assertThatThrownBy(() -> service.listPermissions(currentUser, "orders", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("resource is required");
        verifyNoInteractions(permissionRepository);
    }

    @Test
    void deniesPermissionListingBeforeRepositoryAccessWhenReadPermissionIsMissing() {
        CurrentUser unauthorized = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "user", Set.of("security.role.read"), Set.of());

        assertThatThrownBy(() -> service.listPermissions(unauthorized))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verifyNoInteractions(permissionRepository);
        org.mockito.Mockito.verify(auditService).recordPermissionDenied(
                unauthorized,
                "security.permission.read",
                RequiredScope.ikalCompany(unauthorized.ikalCompanyId()));
    }

    private static Permission permission(
            String code, String domain, String resource, String action, String descriptionEn, String descriptionAr) {
        Permission permission = new Permission(code, domain, resource, action);
        permission.renameDescription(descriptionEn, descriptionAr);
        return permission;
    }
}
