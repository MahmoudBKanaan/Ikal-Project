package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.repository.AccessScopeRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccessScopeServiceTest {
    @Mock private AccessScopeRepository scopes;
    @Mock private PermissionService permissions;
    @Mock private AccessScope scope;

    @Test
    void listsOnlyCurrentCompanyScopesAfterPermissionCheck() {
        UUID companyId = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "admin",
                Set.of("security.scope.read"), Set.of());
        when(scopes.searchAccessible(companyId, "riyadh")).thenReturn(List.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(scope.getIkalCompanyId()).thenReturn(companyId);
        when(scope.getScopeType()).thenReturn(ScopeType.OUTLET);
        when(scope.getScopeId()).thenReturn(resourceId);
        when(scope.getNameEn()).thenReturn("Riyadh Outlet");
        when(scope.getNameAr()).thenReturn("فرع الرياض");

        var result = new AccessScopeService(scopes, permissions).list("  riyadh  ", actor);

        assertThat(result).singleElement().satisfies(item -> {
            assertThat(item.id()).isEqualTo(scopeId);
            assertThat(item.ikalCompanyId()).isEqualTo(companyId);
            assertThat(item.scopeType()).isEqualTo(ScopeType.OUTLET);
            assertThat(item.scopeId()).isEqualTo(resourceId);
            assertThat(item.nameEn()).isEqualTo("Riyadh Outlet");
            assertThat(item.nameAr()).isEqualTo("فرع الرياض");
        });
        verify(permissions).require(actor, "security.scope.read",
                RequiredScope.ikalCompany(companyId));
        verify(scopes).searchAccessible(companyId, "riyadh");
    }
}
