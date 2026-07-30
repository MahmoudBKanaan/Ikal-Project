package com.ikal.ops.security.service;

import com.ikal.ops.security.UserPermissionQueryService;
import com.ikal.ops.security.domain.UserType;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Determines whether an internal principal must complete MFA before authentication finishes. */
@Service
public class PrivilegedMfaPolicy {
    static final Set<String> PRIVILEGED_PERMISSIONS = Set.of(
            "ikal.ceo",
            "system.admin",
            "security.permission.manage",
            "security.role.manage",
            "security.user.manage",
            "audit.security.read");

    private final UserPermissionQueryService permissionQueryService;

    public PrivilegedMfaPolicy(UserPermissionQueryService permissionQueryService) {
        this.permissionQueryService = Objects.requireNonNull(permissionQueryService, "permissionQueryService is required");
    }

    public boolean requiresMfa(UUID userId, UserType userType) {
        if (userType != UserType.INTERNAL && userType != UserType.EMPLOYEE) return false;
        return permissionQueryService.getEffectivePermissions(userId).stream()
                .anyMatch(PRIVILEGED_PERMISSIONS::contains);
    }
}
