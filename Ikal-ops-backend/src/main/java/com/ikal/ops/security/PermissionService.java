package com.ikal.ops.security;

import com.ikal.ops.audit.AuditService;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class PermissionService {

    private final UserPermissionQueryService queryService;
    private final AuditService auditService;

    public PermissionService(UserPermissionQueryService queryService, AuditService auditService) {
        this.queryService = Objects.requireNonNull(queryService, "queryService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    public void require(CurrentUser user, String permissionCode, RequiredScope scope) {
        if (!hasPermission(user, permissionCode, scope)) {
            auditService.recordPermissionDenied(user, permissionCode, scope);
            throw new AccessDeniedException("Missing permission: " + permissionCode);
        }
    }

    public boolean hasPermission(CurrentUser user, String permissionCode, RequiredScope scope) {
        return user != null
                && permissionCode != null
                && user.hasPermission(permissionCode)
                && scope != null
                && scope.isSatisfiedBy(user);
    }

    public void requireAny(CurrentUser user, List<String> permissionCodes, RequiredScope scope) {
        if (permissionCodes == null || permissionCodes.isEmpty() || permissionCodes.stream()
                .noneMatch(permissionCode -> hasPermission(user, permissionCode, scope))) {
            String deniedPermission = permissionCodes == null || permissionCodes.isEmpty()
                    ? "<none>"
                    : String.join(",", permissionCodes);
            auditService.recordPermissionDenied(user, deniedPermission, scope);
            throw new AccessDeniedException("Missing any permission: " + deniedPermission);
        }
    }

    public Set<String> getEffectivePermissions(UUID userId) {
        return queryService.getEffectivePermissions(userId);
    }

    public Set<ResolvedScope> getResolvedScopes(UUID userId) {
        return queryService.getResolvedScopes(userId);
    }
}
