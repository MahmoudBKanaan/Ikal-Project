package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ComplaintBrandAccessTest {
    @Mock PermissionService permissions;

    @Test
    void brandScopedReaderMustPassBothTenantAndExactBrandScope() {
        UUID brandId=UUID.randomUUID(); CurrentUser user=brandUser("complaint.read",brandId);

        ComplaintBrandAccess.require(permissions,user,"complaint.read",brandId);

        verify(permissions).require(user,"complaint.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(permissions).require(user,"complaint.read",RequiredScope.brand(brandId));
    }

    @Test
    void crossBrandReadIsDeniedByExactBrandScope() {
        UUID allowedBrand=UUID.randomUUID(), foreignBrand=UUID.randomUUID();
        CurrentUser user=brandUser("complaint.read",allowedBrand);
        lenient().doThrow(new AccessDeniedException("Missing brand scope"))
                .when(permissions).require(user,"complaint.read",RequiredScope.brand(foreignBrand));

        assertThatThrownBy(() -> ComplaintBrandAccess.require(
                permissions,user,"complaint.read",foreignBrand))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void brandScopedSearchCannotEnumerateAllCompanyComplaints() {
        CurrentUser user=brandUser("complaint.read",UUID.randomUUID());

        assertThatThrownBy(() -> ComplaintBrandAccess.requireSearch(
                permissions,user,"complaint.read",null))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("brand filter");
    }

    @Test
    void explicitCompanyScopeOverridesInheritedBrandScopesForSearch() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "company-manager",
                Set.of("complaint.read"), Set.of(
                        new ResolvedScope(ScopeType.IKAL_COMPANY, companyId),
                        new ResolvedScope(ScopeType.BRAND, brandId)));

        ComplaintBrandAccess.requireSearch(permissions, user, "complaint.read", null);

        verify(permissions).require(user, "complaint.read", RequiredScope.ikalCompany(companyId));
        verify(permissions, never()).require(user, "complaint.read", RequiredScope.brand(brandId));
    }

    @Test
    void explicitCompanyScopeOverridesInheritedBrandScopesForDetailAndActions() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "company-manager",
                Set.of("complaint.manage"), Set.of(
                        new ResolvedScope(ScopeType.IKAL_COMPANY, companyId),
                        new ResolvedScope(ScopeType.BRAND, brandId)));

        ComplaintBrandAccess.require(permissions, user, "complaint.manage", brandId);

        verify(permissions).require(user, "complaint.manage", RequiredScope.ikalCompany(companyId));
        verify(permissions, never()).require(user, "complaint.manage", RequiredScope.brand(brandId));
    }

    @Test
    void brandScopedManagerMustPassExactBrandForWorkflowMutation() {
        UUID brandId=UUID.randomUUID(); CurrentUser user=brandUser("complaint.manage",brandId);

        ComplaintBrandAccess.require(permissions,user,"complaint.manage",brandId);

        verify(permissions).require(user,"complaint.manage",RequiredScope.brand(brandId));
    }

    private static CurrentUser brandUser(String permission, UUID brandId) {
        return new CurrentUser(UUID.randomUUID(),UUID.randomUUID(),"brand-user",
                Set.of(permission),Set.of(new ResolvedScope(ScopeType.BRAND,brandId)));
    }
}
