package com.ikal.ops.security.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserAccessScope;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CreateInternalUserRequest;
import com.ikal.ops.security.dto.InternalUserCreationResponse;
import com.ikal.ops.security.repository.AccessScopeRepository;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.UserAccessScopeRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Provisions internal accounts within the authenticated administrator's Ikal company. */
@Service
public class InternalUserCreationService {

    private static final Logger log = LoggerFactory.getLogger(InternalUserCreationService.class);
    private static final Set<UserType> ALLOWED_TYPES = Set.of(UserType.INTERNAL, UserType.EMPLOYEE);

    private final CurrentUserResolver currentUserResolver;
    private final AppUserRepository userRepository;
    private final UserIdentityRepository identityRepository;
    private final ManagementIdentityProvisioner identityProvisioner;
    private final AccessScopeRepository accessScopeRepository;
    private final UserAccessScopeRepository userAccessScopeRepository;
    private final Clock clock;
    private final PermissionService permissionService;
    private final AuditService auditService;

    @org.springframework.beans.factory.annotation.Autowired
    public InternalUserCreationService(
            CurrentUserResolver currentUserResolver,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            ManagementIdentityProvisioner identityProvisioner,
            AccessScopeRepository accessScopeRepository,
            UserAccessScopeRepository userAccessScopeRepository,
            PermissionService permissionService,
            AuditService auditService) {
        this(currentUserResolver, userRepository, identityRepository, identityProvisioner,
                accessScopeRepository, userAccessScopeRepository, permissionService, auditService, Clock.systemUTC());
    }

    InternalUserCreationService(
            CurrentUserResolver currentUserResolver,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            ManagementIdentityProvisioner identityProvisioner,
            AccessScopeRepository accessScopeRepository,
            UserAccessScopeRepository userAccessScopeRepository,
            PermissionService permissionService,
            AuditService auditService,
            Clock clock) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.identityProvisioner = Objects.requireNonNull(identityProvisioner, "identityProvisioner is required");
        this.accessScopeRepository = Objects.requireNonNull(accessScopeRepository, "accessScopeRepository is required");
        this.userAccessScopeRepository = Objects.requireNonNull(userAccessScopeRepository, "userAccessScopeRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public InternalUserCreationResponse create(CreateInternalUserRequest request) {
        Objects.requireNonNull(request, "request is required");
        if (!ALLOWED_TYPES.contains(request.userType())) {
            throw new AccessDeniedException("Public or privileged system user types cannot be provisioned here");
        }
        return provision(request);
    }

    /** Creates a workforce-independent internal administrator or operations account. */
    @Transactional
    public InternalUserCreationResponse createInternalUser(CreateInternalUserRequest request) {
        requireType(request, UserType.INTERNAL);
        return provision(request);
    }

    /** Creates an employee account for enabled employee self-service capabilities. */
    @Transactional
    public InternalUserCreationResponse createEmployee(CreateInternalUserRequest request) {
        requireType(request, UserType.EMPLOYEE);
        return provision(request);
    }

    private InternalUserCreationResponse provision(CreateInternalUserRequest request) {

        CurrentUser creator = currentUserResolver.currentUser();
        permissionService.require(
                creator, "security.user.manage", RequiredScope.ikalCompany(creator.ikalCompanyId()));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw BusinessRuleException.duplicateEmail();
        }

        UUID companyId = creator.ikalCompanyId();
        AccessScope companyScope = accessScopeRepository
                .findByIkalCompanyIdAndScopeTypeAndScopeId(companyId, ScopeType.IKAL_COMPANY, companyId)
                .filter(scope -> !scope.isDeleted())
                .orElseThrow(BusinessRuleException::generic);

        ManagementIdentityProvisioner.ProvisionedIdentity externalIdentity = identityProvisioner.provision(
                email, request.displayName().trim(), request.temporaryPassword());
        boolean transactionCompensationRegistered = registerRollbackCompensation(externalIdentity.subject());
        try {
            AppUser user = new AppUser(companyId, email, request.displayName().trim(), request.userType());
            user.changePhone(request.phone());
            AppUser savedUser = userRepository.save(user);
            Instant createdAt = Instant.now(clock);

            // LOCAL_PASSWORD is the canonical SKB credential category; providerSubject is
            // the stable Keycloak/OIDC subject and no password is retained by Ikal.
            identityRepository.save(new UserIdentity(
                    savedUser.getId(), LoginProvider.LOCAL_PASSWORD, externalIdentity.subject(),
                    email, request.phone(), true, createdAt));
            userAccessScopeRepository.save(new UserAccessScope(savedUser.getId(), companyScope.getId()));
            auditService.recordUserCreated(
                    companyId, creator.userId(), savedUser.getId(), request.userType(), "KEYCLOAK_PROVISIONING");

            return new InternalUserCreationResponse(
                    savedUser.getId(), companyId, email, request.userType(), true, true);
        } catch (RuntimeException exception) {
            if (!transactionCompensationRegistered) safeDeprovision(externalIdentity.subject());
            throw exception;
        }
    }

    private boolean registerRollbackCompensation(String subject) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return false;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) safeDeprovision(subject);
            }
        });
        return true;
    }

    private void safeDeprovision(String subject) {
        try {
            identityProvisioner.deprovision(subject);
        } catch (RuntimeException exception) {
            log.error("Failed to compensate external management identity provisioning; subjectId={}", subject);
        }
    }

    private static void requireType(CreateInternalUserRequest request, UserType requiredType) {
        Objects.requireNonNull(request, "request is required");
        if (request.userType() != requiredType) {
            throw new AccessDeniedException("Requested user type is not allowed by this provisioning method");
        }
    }
}
