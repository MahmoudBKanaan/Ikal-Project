package com.ikal.ops.security;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.dto.PermissionResponse;
import com.ikal.ops.security.repository.PermissionRepository;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionService {

    private final UserPermissionQueryService queryService;
    private final AuditService auditService;
    private final PermissionRepository permissionRepository;

    /** Compatibility constructor for isolated permission-policy consumers and tests. */
    public PermissionService(UserPermissionQueryService queryService, AuditService auditService) {
        this.queryService = Objects.requireNonNull(queryService, "queryService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.permissionRepository = null;
    }

    @Autowired
    public PermissionService(
            UserPermissionQueryService queryService,
            AuditService auditService,
            PermissionRepository permissionRepository) {
        this.queryService = Objects.requireNonNull(queryService, "queryService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.permissionRepository = Objects.requireNonNull(permissionRepository, "permissionRepository is required");
    }

    public void require(CurrentUser user, String permissionCode, RequiredScope scope) {
        if (!hasPermission(user, permissionCode, scope)) {
            auditService.recordPermissionDenied(user, permissionCode, scope);
            throw new AccessDeniedException("Missing permission: " + permissionCode);
        }
        auditCeoBroadAccess(user, permissionCode, scope);
    }

    public boolean hasPermission(CurrentUser user, String permissionCode, RequiredScope scope) {
        return user != null
                && permissionCode != null
                && user.hasPermission(permissionCode)
                && scope != null
                && scope.isSatisfiedBy(user);
    }

    public void requireAny(CurrentUser user, List<String> permissionCodes, RequiredScope scope) {
        String grantedPermission = permissionCodes == null ? null : permissionCodes.stream()
                .filter(permissionCode -> hasPermission(user, permissionCode, scope))
                .findFirst()
                .orElse(null);
        if (grantedPermission == null) {
            String deniedPermission = permissionCodes == null || permissionCodes.isEmpty()
                    ? "<none>"
                    : String.join(",", permissionCodes);
            auditService.recordPermissionDenied(user, deniedPermission, scope);
            throw new AccessDeniedException("Missing any permission: " + deniedPermission);
        }
        auditCeoBroadAccess(user, grantedPermission, scope);
    }

    public Set<String> getEffectivePermissions(UUID userId) {
        return queryService.getEffectivePermissions(userId);
    }

    public Set<ResolvedScope> getResolvedScopes(UUID userId) {
        return queryService.getResolvedScopes(userId);
    }

    /** Lists the active database-backed permission catalog in stable code order. */
    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions(CurrentUser currentUser) {
        requirePermissionCatalogRead(currentUser);
        return repository().findAllByDeletedAtIsNullOrderByCodeAsc().stream()
                .map(PermissionService::toResponse)
                .toList();
    }

    /** Lists active permissions for one exact domain/resource pair in stable code order. */
    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions(CurrentUser currentUser, String domain, String resource) {
        requirePermissionCatalogRead(currentUser);
        String normalizedDomain = normalizeFilter(domain, "domain");
        String normalizedResource = normalizeFilter(resource, "resource");
        return repository().findByDomainAndResourceAndDeletedAtIsNullOrderByCodeAsc(
                        normalizedDomain, normalizedResource).stream()
                .map(PermissionService::toResponse)
                .toList();
    }

    private void requirePermissionCatalogRead(CurrentUser currentUser) {
        Objects.requireNonNull(currentUser, "currentUser is required");
        require(currentUser, "security.permission.read",
                RequiredScope.ikalCompany(currentUser.ikalCompanyId()));
    }

    private void auditCeoBroadAccess(CurrentUser user, String permissionCode, RequiredScope scope) {
        if (usesCeoBroadScope(user, scope)) {
            auditService.recordCeoBroadAccess(user, permissionCode, scope);
        }
    }

    private static boolean usesCeoBroadScope(CurrentUser user, RequiredScope scope) {
        if (user == null || scope == null || !user.isCeo()) return false;
        if (scope.type() == ScopeType.SELF) return false;
        if (scope.type() == ScopeType.IKAL_COMPANY && user.ikalCompanyId().equals(scope.resourceId())) return false;
        return user.scopes().stream().noneMatch(resolved -> resolved.matches(scope.type(), scope.resourceId()));
    }

    private PermissionRepository repository() {
        if (permissionRepository == null) {
            throw new IllegalStateException("Permission catalog repository is unavailable");
        }
        return permissionRepository;
    }

    private static String normalizeFilter(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static PermissionResponse toResponse(Permission permission) {
        return new PermissionResponse(permission.getId(), permission.getCode(), permission.getDomain(),
                permission.getResource(), permission.getAction(), permission.getDescriptionEn(),
                permission.getDescriptionAr());
    }
}
