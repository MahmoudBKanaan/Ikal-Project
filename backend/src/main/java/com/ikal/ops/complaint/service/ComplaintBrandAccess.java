package com.ikal.ops.complaint.service;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;

final class ComplaintBrandAccess {
    private ComplaintBrandAccess() { }

    static void require(PermissionService permissions, CurrentUser user,
            String permission, UUID brandId) {
        permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
        if (user.allowedBrandIds().isEmpty()) {
            return;
        }
        permissions.require(user, permission, RequiredScope.brand(brandId));
    }

    static void requireSearch(PermissionService permissions, CurrentUser user,
            String permission, UUID brandId) {
        permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
        if (!user.allowedBrandIds().isEmpty() && brandId == null) {
            throw new AccessDeniedException("Brand-scoped complaint access requires a brand filter");
        }
        if (brandId != null && !user.allowedBrandIds().isEmpty()) {
            permissions.require(user, permission, RequiredScope.brand(brandId));
        }
    }
}
