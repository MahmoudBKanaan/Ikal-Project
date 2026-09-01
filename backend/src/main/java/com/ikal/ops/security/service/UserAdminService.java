package com.ikal.ops.security.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.service.CustomerEmailMasker;
import com.ikal.ops.customer.service.CustomerPhoneMasker;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.api.DisableUserResponse;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.UserAccessScope;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserRole;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.dto.UserAssignedScope;
import com.ikal.ops.security.dto.UserIdentityResponse;
import com.ikal.ops.security.dto.UserResponse;
import com.ikal.ops.security.repository.AccessScopeRepository;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RefreshTokenRepository;
import com.ikal.ops.security.repository.RoleRepository;
import com.ikal.ops.security.repository.UserAccessScopeRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.repository.UserRoleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Database-backed administration of users, roles, and scopes within the caller's Ikal company. */
@Service
@Transactional(readOnly = true)
public class UserAdminService {

    private final CurrentUserResolver currentUserResolver;
    private final AppUserRepository userRepository;
    private final UserIdentityRepository identityRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final AccessScopeRepository accessScopeRepository;
    private final UserAccessScopeRepository userAccessScopeRepository;
    private final AccountDisableService accountDisableService;
    private final PermissionService permissionService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;
    private final AuditService auditService;

    @org.springframework.beans.factory.annotation.Autowired
    public UserAdminService(
            CurrentUserResolver currentUserResolver,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            AccessScopeRepository accessScopeRepository,
            UserAccessScopeRepository userAccessScopeRepository,
            AccountDisableService accountDisableService,
            PermissionService permissionService,
            AuditService auditService,
            RefreshTokenRepository refreshTokenRepository) {
        this(currentUserResolver, userRepository, identityRepository, roleRepository, userRoleRepository,
                accessScopeRepository, userAccessScopeRepository, accountDisableService, permissionService,
                auditService, refreshTokenRepository, Clock.systemUTC());
    }

    UserAdminService(
            CurrentUserResolver currentUserResolver,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            AccessScopeRepository accessScopeRepository,
            UserAccessScopeRepository userAccessScopeRepository,
            AccountDisableService accountDisableService,
            PermissionService permissionService,
            AuditService auditService,
            Clock clock) {
        this(currentUserResolver, userRepository, identityRepository, roleRepository, userRoleRepository,
                accessScopeRepository, userAccessScopeRepository, accountDisableService, permissionService,
                auditService, null, clock);
    }

    UserAdminService(
            CurrentUserResolver currentUserResolver,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            AccessScopeRepository accessScopeRepository,
            UserAccessScopeRepository userAccessScopeRepository,
            AccountDisableService accountDisableService,
            PermissionService permissionService,
            AuditService auditService,
            RefreshTokenRepository refreshTokenRepository,
            Clock clock) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.identityRepository = Objects.requireNonNull(identityRepository);
        this.roleRepository = Objects.requireNonNull(roleRepository);
        this.userRoleRepository = Objects.requireNonNull(userRoleRepository);
        this.accessScopeRepository = Objects.requireNonNull(accessScopeRepository);
        this.userAccessScopeRepository = Objects.requireNonNull(userAccessScopeRepository);
        this.accountDisableService = Objects.requireNonNull(accountDisableService);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.auditService = Objects.requireNonNull(auditService);
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = Objects.requireNonNull(clock);
    }

    public List<UserResponse> getUsers() {
        CurrentUser actor = currentUserResolver.currentUser();
        boolean includeSensitiveFields = actor.hasPermission("security.user.manage");
        return userRepository.searchAccessible(actor.ikalCompanyId(), null).stream()
                .map(user -> toResponse(user, includeSensitiveFields, true))
                .toList();
    }

    public UserResponse getUser(UUID userId) {
        CurrentUser actor = currentUserResolver.currentUser();
        if (!actor.hasPermission("security.user.read")
                && !actor.hasPermission("security.user.manage")) {
            permissionService.require(
                    actor, "security.user.read", RequiredScope.ikalCompany(actor.ikalCompanyId()));
        }
        return toResponse(
                accessibleUser(userId, actor.ikalCompanyId()),
                actor.hasPermission("security.user.manage"),
                false);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        requireSameCompany(request.ikalCompanyId(), actor.ikalCompanyId());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String subject = request.providerSubject().trim();
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw BusinessRuleException.duplicateEmail();
        }
        if (identityRepository.findByProviderAndProviderSubject(request.loginProvider(), subject).isPresent()) {
            throw BusinessRuleException.generic();
        }

        AppUser user = new AppUser(actor.ikalCompanyId(), email, request.displayName().trim(), request.userType());
        user.changePhone(request.phone());
        AppUser saved = userRepository.save(user);
        identityRepository.save(new UserIdentity(saved.getId(), request.loginProvider(), subject, email,
                request.phone(), request.identityVerified(), Instant.now(clock)));
        auditService.recordUserCreated(
                actor.ikalCompanyId(), actor.userId(), saved.getId(), request.userType(), "SECURITY_ADMIN");
        return toResponse(saved, true, false);
    }

    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        LinkedHashSet<String> changedFields = new LinkedHashSet<>();
        if (request.displayName() != null) {
            user.changeDisplayName(request.displayName());
            changedFields.add("displayName");
        }
        if (request.phone() != null) {
            user.changePhone(request.phone());
            changedFields.add("phone");
        }
        if (request.status() == UserStatus.ACTIVE) {
            user.activate();
            changedFields.add("status");
        }
        if (request.status() == UserStatus.DISABLED) {
            accountDisableService.disableUser(userId, "Disabled by user administrator");
            changedFields.add("status");
        }
        if (Boolean.TRUE.equals(request.mfaEnabled())) {
            user.enableMfa();
            changedFields.add("mfaEnabled");
        }
        if (Boolean.FALSE.equals(request.mfaEnabled())) {
            user.disableMfa();
            changedFields.add("mfaEnabled");
        }
        AppUser saved = userRepository.save(user);
        auditService.recordUserUpdated(actor.ikalCompanyId(), actor.userId(), userId, changedFields);
        return toResponse(saved, true, false);
    }

    /** Updates user-facing profile metadata without changing authentication or authorization state. */
    @Transactional
    public UserResponse updateProfileMetadata(UUID userId, String displayName, String phone) {
        if (displayName == null && phone == null) {
            throw new IllegalArgumentException("At least one profile metadata field is required");
        }
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        LinkedHashSet<String> changedFields = new LinkedHashSet<>();
        if (displayName != null) {
            user.changeDisplayName(displayName);
            changedFields.add("displayName");
        }
        if (phone != null) {
            user.changePhone(phone);
            changedFields.add("phone");
        }
        AppUser saved = userRepository.save(user);
        auditService.recordUserUpdated(actor.ikalCompanyId(), actor.userId(), userId, changedFields);
        return toResponse(saved, true, false);
    }

    /** Updates only the display name and its normalized Arabic/English search representation. */
    @Transactional
    public UserResponse updateUserDisplayName(UUID userId, String displayName) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        user.changeDisplayName(displayName);
        AppUser saved = userRepository.save(user);
        auditService.recordUserUpdated(
                actor.ikalCompanyId(), actor.userId(), userId, List.of("displayName"));
        return toResponse(saved, true, false);
    }

    /** Updates or clears only the profile phone and its normalized phone search representation. */
    @Transactional
    public UserResponse updateUserPhone(UUID userId, String phone) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        user.changePhone(phone);
        AppUser saved = userRepository.save(user);
        auditService.recordUserUpdated(actor.ikalCompanyId(), actor.userId(), userId, List.of("phone"));
        return toResponse(saved, true, false);
    }

    /** Explicit administrative disable operation; includes session revocation and self-disable protection. */
    @Transactional
    public DisableUserResponse disableUser(UUID userId, String reason) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        return accountDisableService.disableUser(userId, reason);
    }

    /** Canonical activate operation. Already-active users return the current projection unchanged. */
    @Transactional
    public UserResponse activateUser(UUID userId) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        if (user.getStatus() != UserStatus.ACTIVE) {
            user.activate();
            user = userRepository.save(user);
            auditService.recordUserUpdated(
                    actor.ikalCompanyId(), actor.userId(), userId, List.of("status"));
        }
        return toResponse(user, true, false);
    }

    @Transactional
    public UserResponse assignRole(UUID userId, AssignRoleRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        if (assignActiveRole(user, request.roleId(), actor)) {
            auditService.recordRoleAssigned(
                    actor.ikalCompanyId(), actor.userId(), userId, request.roleId());
        }
        return toResponse(user, true, false);
    }

    /** Atomically assigns active, company-scoped roles, ignoring duplicate and existing assignments. */
    @Transactional
    public UserResponse assignRoles(UUID userId, Collection<UUID> roleIds) {
        LinkedHashSet<UUID> uniqueRoleIds = validatedRoleIds(roleIds);
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        LinkedHashSet<UUID> assignedRoleIds = new LinkedHashSet<>();
        uniqueRoleIds.forEach(roleId -> {
            if (assignActiveRole(user, roleId, actor)) {
                assignedRoleIds.add(roleId);
            }
        });
        assignedRoleIds.forEach(roleId -> auditService.recordRoleAssigned(
                actor.ikalCompanyId(), actor.userId(), userId, roleId));
        return toResponse(user, true, false);
    }

    /** Soft-removes one role assignment while preserving its audit history. */
    @Transactional
    public UserResponse removeRole(UUID userId, UUID roleId) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        removeScopedRole(user, roleId, actor);
        return toResponse(user, true, false);
    }

    /** Atomically soft-removes company-scoped role assignments, ignoring duplicates and absences. */
    @Transactional
    public UserResponse removeRoles(UUID userId, Collection<UUID> roleIds) {
        LinkedHashSet<UUID> uniqueRoleIds = validatedRoleIds(roleIds);
        CurrentUser actor = currentUserResolver.currentUser();
        requireUserManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        uniqueRoleIds.forEach(roleId -> removeScopedRole(user, roleId, actor));
        return toResponse(user, true, false);
    }

    @Transactional
    public UserResponse assignScope(UUID userId, AssignScopeRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireScopeManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        if (assignScopedAccess(user, request.accessScopeId(), actor)) {
            auditService.recordScopeAssigned(
                    actor.ikalCompanyId(), actor.userId(), userId, request.accessScopeId());
        }
        return toResponse(user, actor.hasPermission("security.user.manage"), false);
    }

    /** Atomically assigns company-scoped access scopes, ignoring duplicate and existing assignments. */
    @Transactional
    public UserResponse assignScopes(UUID userId, Collection<UUID> accessScopeIds) {
        LinkedHashSet<UUID> uniqueScopeIds = validatedScopeIds(accessScopeIds);
        CurrentUser actor = currentUserResolver.currentUser();
        requireScopeManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        LinkedHashSet<UUID> assignedScopeIds = new LinkedHashSet<>();
        uniqueScopeIds.forEach(scopeId -> {
            if (assignScopedAccess(user, scopeId, actor)) {
                assignedScopeIds.add(scopeId);
            }
        });
        assignedScopeIds.forEach(scopeId -> auditService.recordScopeAssigned(
                actor.ikalCompanyId(), actor.userId(), userId, scopeId));
        return toResponse(user, actor.hasPermission("security.user.manage"), false);
    }

    /** Soft-removes one access-scope assignment while preserving audit history. */
    @Transactional
    public UserResponse removeScope(UUID userId, UUID accessScopeId) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireScopeManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        removeScopedAccess(user, accessScopeId, actor);
        return toResponse(user, actor.hasPermission("security.user.manage"), false);
    }

    /** Atomically soft-removes company-scoped access assignments, ignoring duplicates and absences. */
    @Transactional
    public UserResponse removeScopes(UUID userId, Collection<UUID> accessScopeIds) {
        LinkedHashSet<UUID> uniqueScopeIds = validatedScopeIds(accessScopeIds);
        CurrentUser actor = currentUserResolver.currentUser();
        requireScopeManage(actor);
        AppUser user = accessibleUser(userId, actor.ikalCompanyId());
        uniqueScopeIds.forEach(scopeId -> removeScopedAccess(user, scopeId, actor));
        return toResponse(user, actor.hasPermission("security.user.manage"), false);
    }

    private AppUser accessibleUser(UUID userId, UUID companyId) {
        return userRepository.findAccessibleById(Objects.requireNonNull(userId), companyId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("user"));
    }

    private void requireUserManage(CurrentUser actor) {
        permissionService.require(
                actor, "security.user.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
    }

    private void requireScopeManage(CurrentUser actor) {
        permissionService.require(
                actor, "security.scope.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
    }

    private boolean assignActiveRole(AppUser user, UUID roleId, CurrentUser actor) {
        requireActiveAssignmentTarget(user);
        Role role = roleRepository.findAccessibleById(
                        Objects.requireNonNull(roleId, "roleId is required"), actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("role"));
        if (role.getStatus() != RoleStatus.ACTIVE) {
            throw BusinessRuleException.invalidTransition();
        }
        AccessAssignmentPolicy.requireRoleCompatible(user.getUserType(), role.getCode());
        if (userRoleRepository.existsByUserIdAndRoleIdAndDeletedAtIsNull(user.getId(), role.getId())) return false;
        userRoleRepository.findByUserIdAndRoleId(user.getId(), role.getId())
                .ifPresentOrElse(assignment -> {
                    assignment.restore(actor.userId());
                    userRoleRepository.save(assignment);
                }, () -> userRoleRepository.save(new UserRole(user.getId(), role.getId())));
        return true;
    }

    private void removeScopedRole(AppUser user, UUID roleId, CurrentUser actor) {
        Role role = roleRepository.findAccessibleById(Objects.requireNonNull(roleId, "roleId is required"),
                        actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("role"));
        if (userAccessScopeRepository.hasActiveScopeType(user.getId(), ScopeType.IKAL_COMPANY)) {
            LinkedHashSet<String> remainingRoleCodes = new LinkedHashSet<>(
                    roleRepository.findActiveCodesByUserId(user.getId()));
            remainingRoleCodes.remove(role.getCode());
            if (!AccessAssignmentPolicy.qualifiesForCompanyScope(user.getUserType(), remainingRoleCodes)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Remove the explicit company scope before removing its last qualifying role");
            }
        }
        userRoleRepository.findByUserIdAndRoleIdAndDeletedAtIsNull(user.getId(), role.getId())
                .ifPresent(assignment -> {
                    assignment.markDeleted(actor.userId());
                    userRoleRepository.save(assignment);
                    auditService.recordRoleRemoved(
                            actor.ikalCompanyId(), actor.userId(), user.getId(), role.getId());
                });
    }

    private static LinkedHashSet<UUID> validatedRoleIds(Collection<UUID> roleIds) {
        Objects.requireNonNull(roleIds, "roleIds are required");
        LinkedHashSet<UUID> uniqueRoleIds = new LinkedHashSet<>(roleIds);
        if (uniqueRoleIds.isEmpty() || uniqueRoleIds.contains(null)) {
            throw new IllegalArgumentException("At least one non-null roleId is required");
        }
        return uniqueRoleIds;
    }

    private boolean assignScopedAccess(AppUser user, UUID accessScopeId, CurrentUser actor) {
        requireActiveAssignmentTarget(user);
        AccessScope scope = accessScopeRepository.findAccessibleById(
                        Objects.requireNonNull(accessScopeId, "accessScopeId is required"), actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("access_scope"));
        AccessAssignmentPolicy.requireScopeCompatible(
                user.getUserType(), scope.getScopeType(),
                new LinkedHashSet<>(roleRepository.findActiveCodesByUserId(user.getId())), actor);
        if (userAccessScopeRepository.existsByUserIdAndAccessScopeIdAndDeletedAtIsNull(user.getId(), scope.getId())) {
            return false;
        }
        userAccessScopeRepository.findByUserIdAndAccessScopeId(user.getId(), scope.getId())
                .ifPresentOrElse(assignment -> {
                    assignment.restore(actor.userId());
                    userAccessScopeRepository.save(assignment);
                }, () -> userAccessScopeRepository.save(new UserAccessScope(user.getId(), scope.getId())));
        return true;
    }

    private static void requireActiveAssignmentTarget(AppUser user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Roles and scopes can be assigned only to active accounts");
        }
    }

    private static LinkedHashSet<UUID> validatedScopeIds(Collection<UUID> accessScopeIds) {
        Objects.requireNonNull(accessScopeIds, "accessScopeIds are required");
        LinkedHashSet<UUID> uniqueScopeIds = new LinkedHashSet<>(accessScopeIds);
        if (uniqueScopeIds.isEmpty() || uniqueScopeIds.contains(null)) {
            throw new IllegalArgumentException("At least one non-null accessScopeId is required");
        }
        return uniqueScopeIds;
    }

    private void removeScopedAccess(AppUser user, UUID accessScopeId, CurrentUser actor) {
        AccessScope scope = accessScopeRepository.findAccessibleById(
                        Objects.requireNonNull(accessScopeId, "accessScopeId is required"), actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("access_scope"));
        userAccessScopeRepository.findByUserIdAndAccessScopeIdAndDeletedAtIsNull(user.getId(), scope.getId())
                .ifPresent(assignment -> {
                    assignment.markDeleted(actor.userId());
                    userAccessScopeRepository.save(assignment);
                    auditService.recordScopeRemoved(
                            actor.ikalCompanyId(), actor.userId(), user.getId(), scope.getId());
                });
    }

    private static void requireSameCompany(UUID requested, UUID actual) {
        if (!actual.equals(requested)) throw NotFoundOrAccessDeniedException.forResource("user");
    }

    private UserResponse toResponse(AppUser user, boolean includeSensitiveFields, boolean directoryList) {
        boolean revealContacts = includeSensitiveFields && !directoryList;
        List<UserIdentityResponse> identities = revealContacts
                ? identityRepository.findByUserId(user.getId()).stream()
                        .map(identity -> new UserIdentityResponse(identity.getId(), identity.getProvider(),
                                identity.getEmail(), identity.getPhone(), identity.isVerified(),
                                identity.getLinkedAt()))
                        .toList()
                : List.of();
        Instant now = Instant.now(clock);
        Instant lockedUntil = user.getLoginLockedUntil();
        boolean accountLocked = lockedUntil != null && now.isBefore(lockedUntil);
        int activeSessions = refreshTokenRepository == null
                ? 0
                : refreshTokenRepository.findByUserIdAndRevokedAtIsNull(user.getId()).size();
        return new UserResponse(
                user.getId(),
                user.getIkalCompanyId(),
                revealContacts ? user.getEmail() : null,
                revealContacts ? user.getPhone() : null,
                user.getDisplayName(),
                user.getUserType(),
                user.getStatus(),
                user.isMfaEnabled(),
                identities,
                CustomerEmailMasker.mask(user.getEmail()),
                CustomerPhoneMasker.mask(user.getPhone()),
                user.getLastLoginAt(),
                accountLocked,
                activeSessions,
                assignedRoleCodes(user),
                assignedScopes(user));
    }

    private List<String> assignedRoleCodes(AppUser user) {
        return userRoleRepository.findByUserId(user.getId()).stream()
                .filter(assignment -> !assignment.isDeleted())
                .map(UserRole::getRoleId)
                .map(roleId -> roleRepository.findAccessibleById(roleId, user.getIkalCompanyId()).orElse(null))
                .filter(Objects::nonNull)
                .filter(role -> role.getStatus() == RoleStatus.ACTIVE)
                .map(Role::getCode)
                .sorted()
                .toList();
    }

    private List<UserAssignedScope> assignedScopes(AppUser user) {
        return userAccessScopeRepository.findByUserId(user.getId()).stream()
                .filter(assignment -> !assignment.isDeleted())
                .map(UserAccessScope::getAccessScopeId)
                .map(scopeId ->
                        accessScopeRepository.findAccessibleById(scopeId, user.getIkalCompanyId()).orElse(null))
                .filter(Objects::nonNull)
                .map(scope -> new UserAssignedScope(scope.getId(), scope.getScopeType(), scope.getScopeId()))
                .toList();
    }
}
