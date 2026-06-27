package com.edrak.ops.security;

import java.util.Set;
import java.util.UUID;

public interface PermissionService {

    void require(CurrentUser user, String permissionCode, Scope scope);

    boolean hasPermission(CurrentUser user, String permissionCode, Scope scope);

    Set<String> getEffectivePermissions(UUID userId);

    Set<Scope> getUserScopes(UUID userId);
}

