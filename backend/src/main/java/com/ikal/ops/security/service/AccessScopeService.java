package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.dto.AccessScopeResponse;
import com.ikal.ops.security.repository.AccessScopeRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Tenant-scoped catalog used by IFM when assigning access scopes to users. */
@Service
public class AccessScopeService {
    public static final String READ_PERMISSION = "security.scope.read";

    private final AccessScopeRepository scopes;
    private final PermissionService permissions;

    public AccessScopeService(AccessScopeRepository scopes, PermissionService permissions) {
        this.scopes = Objects.requireNonNull(scopes, "scopes is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    @Transactional(readOnly = true)
    public List<AccessScopeResponse> list(String query, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, READ_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        String normalized = StringUtils.hasText(query) ? query.trim() : null;
        List<AccessScope> accessible = normalized == null
                ? scopes.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEnAsc(
                        user.ikalCompanyId())
                : scopes.searchAccessible(user.ikalCompanyId(), normalized);
        return accessible.stream()
                .map(AccessScopeService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccessScopeResponse get(UUID id, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Objects.requireNonNull(id, "id is required");
        permissions.require(user, READ_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        AccessScope scope = scopes.findAccessibleById(id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("scope"));
        return toResponse(scope);
    }

    private static AccessScopeResponse toResponse(AccessScope scope) {
        return new AccessScopeResponse(scope.getId(), scope.getIkalCompanyId(),
                scope.getScopeType(), scope.getScopeId(), scope.getNameEn(), scope.getNameAr());
    }
}
