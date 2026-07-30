package com.ikal.ops.security.service;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/** Resolves privileged MFA requirements from the current database-backed principal. */
@Service
public class MfaRequirementResolver {
    private final CurrentUserResolver currentUserResolver;
    private final AppUserRepository userRepository;
    private final PrivilegedMfaPolicy privilegedMfaPolicy;

    public MfaRequirementResolver(
            CurrentUserResolver currentUserResolver,
            AppUserRepository userRepository,
            PrivilegedMfaPolicy privilegedMfaPolicy) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.privilegedMfaPolicy = Objects.requireNonNull(privilegedMfaPolicy, "privilegedMfaPolicy is required");
    }

    public boolean currentUserRequiresMfa() {
        CurrentUser current = currentUserResolver.currentUser();
        AppUser user = userRepository.findById(current.userId())
                .filter(value -> !value.isDeleted())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user is unavailable"));
        boolean internalUser = user.getUserType() == UserType.INTERNAL
                || user.getUserType() == UserType.EMPLOYEE;
        return internalUser && (user.isMfaEnabled()
                || privilegedMfaPolicy.requiresMfa(user.getId(), user.getUserType()));
    }
}
