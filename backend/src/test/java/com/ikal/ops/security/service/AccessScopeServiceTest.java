package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.repository.AccessScopeRepository;
import java.util.List;
import java.util.Optional;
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

    @Test
    void listsUnfilteredCatalogWithoutBindingANullSearchParameter() {
        UUID companyId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "admin",
                Set.of("security.scope.read"), Set.of());
        when(scopes.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(companyId))
                .thenReturn(List.of());

        var result = new AccessScopeService(scopes, permissions).list(null, actor);

        assertThat(result).isEmpty();
        verify(permissions).require(actor, "security.scope.read",
                RequiredScope.ikalCompany(companyId));
        verify(scopes).findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(companyId);
        verify(scopes, never()).searchAccessible(companyId, null);
    }

    @Test
    void readsCanonicalScopeDetailAfterPermissionCheck() {
        UUID companyId = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "admin",
                Set.of("security.scope.read"), Set.of());
        when(scopes.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(scope.getIkalCompanyId()).thenReturn(companyId);
        when(scope.getScopeType()).thenReturn(ScopeType.BRAND);
        when(scope.getScopeId()).thenReturn(resourceId);
        when(scope.getNameEn()).thenReturn("Luqma");
        when(scope.getNameAr()).thenReturn("لقمة");

        var result = new AccessScopeService(scopes, permissions).get(scopeId, actor);

        assertThat(result.id()).isEqualTo(scopeId);
        assertThat(result.scopeType()).isEqualTo(ScopeType.BRAND);
        assertThat(result.scopeId()).isEqualTo(resourceId);
        verify(permissions).require(actor, "security.scope.read",
                RequiredScope.ikalCompany(companyId));
        verify(scopes).findAccessibleById(scopeId, companyId);
    }

    @Test
    void concealsScopeOutsideAuthenticatedCompany() {
        UUID companyId = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "admin",
                Set.of("security.scope.read"), Set.of());
        when(scopes.findAccessibleById(scopeId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new AccessScopeService(scopes, permissions).get(scopeId, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(scopes).findAccessibleById(scopeId, companyId);
    }

    @Test
    void rejectsScopeDetailBeforeLookupWhenReadPermissionIsMissing() {
        UUID companyId = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "admin",
                Set.of(), Set.of());
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissions)
                .require(actor, "security.scope.read", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> new AccessScopeService(scopes, permissions).get(scopeId, actor))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(scopes, never()).findAccessibleById(scopeId, companyId);
    }
}
