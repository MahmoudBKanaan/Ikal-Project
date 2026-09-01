package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.UserAccessScope;
import com.ikal.ops.security.domain.UserRole;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.CreateInternalUserRequest;
import com.ikal.ops.security.dto.InternalUserCreationResponse;
import com.ikal.ops.security.repository.AccessScopeRepository;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RoleRepository;
import com.ikal.ops.security.repository.UserAccessScopeRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.repository.UserRoleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class InternalUserCreationServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-13T11:00:00Z");

    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private AppUserRepository userRepository;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private ManagementIdentityProvisioner identityProvisioner;
    @Mock private AccessScopeRepository accessScopeRepository;
    @Mock private UserAccessScopeRepository userAccessScopeRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private AppUser savedUser;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;

    private InternalUserCreationService service;

    @BeforeEach
    void setUp() {
        service = new InternalUserCreationService(
                currentUserResolver,
                userRepository,
                identityRepository,
                identityProvisioner,
                accessScopeRepository,
                userAccessScopeRepository,
                roleRepository,
                userRoleRepository,
                permissionService,
                auditService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void atomicallyPersistsAdministratorSelectedRoleAndExactCompanyScope() {
        UUID creatorId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();
        Role role = org.mockito.Mockito.mock(Role.class);
        AccessScope scope = org.mockito.Mockito.mock(AccessScope.class);
        CurrentUser creator = new CurrentUser(
                creatorId, companyId, "administrator",
                Set.of("security.user.manage", "system.admin"),
                Set.of(new com.ikal.ops.security.ResolvedScope(ScopeType.IKAL_COMPANY, companyId)));
        when(currentUserResolver.currentUser()).thenReturn(creator);
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("manager@example.com"))
                .thenReturn(false);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(role.getCode()).thenReturn("system.admin");
        when(role.getStatus()).thenReturn(RoleStatus.ACTIVE);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(scope.getScopeType()).thenReturn(ScopeType.IKAL_COMPANY);
        when(userRepository.save(any(AppUser.class))).thenReturn(savedUser);
        when(savedUser.getId()).thenReturn(userId);
        when(identityProvisioner.provision(
                "manager@example.com", "Manager", "temporary pass 123"))
                .thenReturn(new ManagementIdentityProvisioner.ProvisionedIdentity("keycloak-manager"));

        InternalUserCreationResponse response = service.createInternalUser(new CreateInternalUserRequest(
                "manager@example.com", "Manager", null, UserType.INTERNAL,
                "temporary pass 123", Set.of(roleId), Set.of(scopeId)));

        verify(userRoleRepository).save(any(UserRole.class));
        verify(userAccessScopeRepository).save(any(UserAccessScope.class));
        verify(auditService).recordRoleAssigned(companyId, creatorId, userId, roleId);
        verify(auditService).recordScopeAssigned(companyId, creatorId, userId, scopeId);
        assertThat(response.companyScopeAssigned()).isTrue();
    }

    @Test
    void provisionsTenantOnlyEmployeeWithoutImplicitCompanyScope() {
        UUID creatorId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                creatorId, companyId, "admin-subject", Set.of("security.user.manage"), Set.of()));
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("employee@example.com"))
                .thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenReturn(savedUser);
        when(savedUser.getId()).thenReturn(userId);
        when(identityProvisioner.provision(
                "employee@example.com", "Employee Name", "temporary pass 123"))
                .thenReturn(new ManagementIdentityProvisioner.ProvisionedIdentity("keycloak-employee-subject"));

        InternalUserCreationResponse response = service.createEmployee(new CreateInternalUserRequest(
                " EMPLOYEE@Example.COM ", " Employee Name ", "+966500000000",
                UserType.EMPLOYEE, "temporary pass 123"));

        assertThat(response).isEqualTo(new InternalUserCreationResponse(
                userId, companyId, "employee@example.com", UserType.EMPLOYEE, true, false));
        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(userCaptor.getValue().getUserType()).isEqualTo(UserType.EMPLOYEE);
        assertThat(userCaptor.getValue().getPhone()).isEqualTo("+966500000000");

        ArgumentCaptor<UserIdentity> identityCaptor = ArgumentCaptor.forClass(UserIdentity.class);
        verify(identityRepository).save(identityCaptor.capture());
        assertThat(identityCaptor.getValue().getProvider()).isEqualTo(LoginProvider.LOCAL_PASSWORD);
        assertThat(identityCaptor.getValue().getProviderSubject()).isEqualTo("keycloak-employee-subject");
        assertThat(identityCaptor.getValue().isVerified()).isTrue();

        verify(userAccessScopeRepository, never()).save(any());
        verify(auditService).recordUserCreated(
                companyId, creatorId, userId, UserType.EMPLOYEE, "KEYCLOAK_PROVISIONING");
    }

    @Test
    void createsInternalUserThroughExplicitServiceMethod() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                UUID.randomUUID(), companyId, "admin-subject", Set.of("security.user.manage"), Set.of()));
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("manager@example.com"))
                .thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenReturn(savedUser);
        when(savedUser.getId()).thenReturn(userId);
        when(identityProvisioner.provision(
                "manager@example.com", "Manager", "temporary pass 123"))
                .thenReturn(new ManagementIdentityProvisioner.ProvisionedIdentity("keycloak-manager-subject"));

        InternalUserCreationResponse response = service.createInternalUser(new CreateInternalUserRequest(
                "manager@example.com", "Manager", null, UserType.INTERNAL, "temporary pass 123"));

        assertThat(response.userType()).isEqualTo(UserType.INTERNAL);
        assertThat(response.passwordResetRequired()).isTrue();
        assertThat(response.companyScopeAssigned()).isFalse();
    }

    @Test
    void explicitMethodsCannotBeUsedToCreateTheWrongAccountType() {
        CreateInternalUserRequest employee = new CreateInternalUserRequest(
                "employee@example.com", "Employee", null, UserType.EMPLOYEE, "temporary pass 123");
        CreateInternalUserRequest internal = new CreateInternalUserRequest(
                "manager@example.com", "Manager", null, UserType.INTERNAL, "temporary pass 123");

        assertThatThrownBy(() -> service.createInternalUser(employee)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.createEmployee(internal)).isInstanceOf(AccessDeniedException.class);
        verify(currentUserResolver, never()).currentUser();
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsCustomerAndSystemTypesBeforeResolvingCreator() {
        for (UserType forbidden : Set.of(UserType.CUSTOMER, UserType.APPLICANT, UserType.SYSTEM)) {
            assertThatThrownBy(() -> service.create(new CreateInternalUserRequest(
                            "user@example.com", "User", null, forbidden, "temporary pass 123")))
                    .isInstanceOf(AccessDeniedException.class);
        }
        verify(currentUserResolver, never()).currentUser();
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateEmailWithoutCreatingCredentialOrScope() {
        UUID companyId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                UUID.randomUUID(), companyId, "admin-subject", Set.of(), Set.of()));
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("employee@example.com"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateInternalUserRequest(
                        "employee@example.com", "Employee", null,
                        UserType.INTERNAL, "temporary pass 123")))
                .isInstanceOf(BusinessRuleException.class);

        verify(userRepository, never()).save(any());
        verify(identityProvisioner, never()).provision(any(), any(), any());
        verify(userAccessScopeRepository, never()).save(any());
    }

    @Test
    void requiresUserManageBeforeProvisioningInternalAccount() {
        UUID companyId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), companyId, "admin", Set.of(), Set.of());
        when(currentUserResolver.currentUser()).thenReturn(actor);
        org.mockito.Mockito.doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.user.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.createInternalUser(new CreateInternalUserRequest(
                        "manager@example.com", "Manager", null,
                        UserType.INTERNAL, "temporary pass 123")))
                .isInstanceOf(AccessDeniedException.class);
        verify(userRepository, never()).existsByEmailIgnoreCaseAndDeletedAtIsNull(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void removesKeycloakIdentityWhenBackendPersistenceFails() {
        UUID companyId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("security.user.manage"), Set.of());
        when(currentUserResolver.currentUser()).thenReturn(actor);
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("manager@example.com"))
                .thenReturn(false);
        when(identityProvisioner.provision(
                "manager@example.com", "Manager", "temporary pass 123"))
                .thenReturn(new ManagementIdentityProvisioner.ProvisionedIdentity("keycloak-subject"));
        when(userRepository.save(any(AppUser.class))).thenThrow(new IllegalStateException("database failed"));

        assertThatThrownBy(() -> service.createInternalUser(new CreateInternalUserRequest(
                        "manager@example.com", "Manager", null,
                        UserType.INTERNAL, "temporary pass 123")))
                .isInstanceOf(IllegalStateException.class);

        verify(identityProvisioner).deprovision("keycloak-subject");
        verify(identityRepository, never()).save(any());
    }
}
