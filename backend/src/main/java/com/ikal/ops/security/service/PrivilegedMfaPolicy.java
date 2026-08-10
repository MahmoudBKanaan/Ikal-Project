package com.ikal.ops.security.service;

import com.ikal.ops.security.UserPermissionQueryService;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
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
    private final AppUserRepository userRepository;
    private final Set<String> exemptEmails;

    public PrivilegedMfaPolicy(
            UserPermissionQueryService permissionQueryService,
            AppUserRepository userRepository,
            @Value("${ikal.auth.mfa.exempt-emails:}") Set<String> exemptEmails) {
        this.permissionQueryService = Objects.requireNonNull(permissionQueryService, "permissionQueryService is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.exemptEmails = Objects.requireNonNull(exemptEmails, "exemptEmails is required").stream()
                .filter(email -> email != null && !email.isBlank())
                .map(email -> email.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean requiresMfa(UUID userId, UserType userType) {
        if (userType != UserType.INTERNAL && userType != UserType.EMPLOYEE) return false;
        if (userRepository.findById(userId)
                .map(user -> user.getEmail().trim().toLowerCase(Locale.ROOT))
                .filter(exemptEmails::contains)
                .isPresent()) {
            return false;
        }
        return permissionQueryService.getEffectivePermissions(userId).stream()
                .anyMatch(PRIVILEGED_PERMISSIONS::contains);
    }
}
