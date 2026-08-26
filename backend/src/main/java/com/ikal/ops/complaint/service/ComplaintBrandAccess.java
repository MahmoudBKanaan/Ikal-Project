package com.ikal.ops.complaint.service;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;

final class ComplaintBrandAccess {
    private ComplaintBrandAccess() { }

    static void require(PermissionService permissions, CurrentUser user,
            String permission, UUID brandId) {
        permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
        if (!requiresBrandScope(user)) {
            return;
        }
        permissions.require(user, permission, RequiredScope.brand(brandId));
    }

    static void requireSearch(PermissionService permissions, CurrentUser user,
            String permission, UUID brandId) {
        permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
        if (requiresBrandScope(user) && brandId == null) {
            throw new AccessDeniedException("Brand-scoped complaint access requires a brand filter");
        }
        if (brandId != null && requiresBrandScope(user)) {
            permissions.require(user, permission, RequiredScope.brand(brandId));
        }
    }

    /**
     * A company-wide grant takes precedence over narrower grants that may also
     * be inherited from the same role. The absence of explicit resource scopes
     * retains the existing tenant-wide permission behaviour.
     */
    static boolean requiresBrandScope(CurrentUser user) {
        boolean hasCompanyGrant = user.scopes().stream().anyMatch(scope ->
                scope.matches(ScopeType.IKAL_COMPANY, user.ikalCompanyId()));
        return !user.isCeo() && !hasCompanyGrant && !user.allowedBrandIds().isEmpty();
    }
}
