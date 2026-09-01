package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AccessScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.domain.UserRole;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.repository.AccessScopeRepository;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.RoleRepository;
import com.ikal.ops.security.repository.UserAccessScopeRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.repository.UserRoleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private AppUserRepository userRepository;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private AccessScopeRepository accessScopeRepository;
    @Mock private UserAccessScopeRepository userAccessScopeRepository;
    @Mock private AccountDisableService accountDisableService;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private AppUser user;
    @Mock private Role role;
    @Mock private AccessScope scope;

    private UUID companyId;
    private UUID userId;
    private UserAdminService service;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        userId = UUID.randomUUID();
        service = new UserAdminService(currentUserResolver, userRepository, identityRepository,
                roleRepository, userRoleRepository, accessScopeRepository, userAccessScopeRepository,
                accountDisableService, permissionService,
                auditService,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(
                new CurrentUser(UUID.randomUUID(), companyId, "admin", Set.of("security.user.manage"), Set.of()));
        org.mockito.Mockito.lenient().when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        org.mockito.Mockito.lenient().when(user.getUserType()).thenReturn(UserType.INTERNAL);
    }

    @Test
    void rejectsCreatingUserForAnotherCompany() {
        CreateUserRequest request = new CreateUserRequest(UUID.randomUUID(), "user@example.com", "User", null,
                UserType.INTERNAL, LoginProvider.GOOGLE, "google-subject", true);

        assertThatThrownBy(() -> service.createUser(request))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void readOnlyUserListingRedactsSensitiveFieldsAndSkipsIdentityLookup() {
        CurrentUser reader = new CurrentUser(
                UUID.randomUUID(), companyId, "reader", Set.of("security.user.read"), Set.of());
        when(currentUserResolver.currentUser()).thenReturn(reader);
        when(userRepository.searchAccessible(companyId, null)).thenReturn(java.util.List.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getDisplayName()).thenReturn("Employee");
        when(user.getUserType()).thenReturn(UserType.EMPLOYEE);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        com.ikal.ops.security.dto.UserResponse response = service.getUsers().getFirst();

        assertThat(response.email()).isNull();
        assertThat(response.phone()).isNull();
        assertThat(response.mfaEnabled()).isFalse();
        assertThat(response.identities()).isEmpty();
        assertThat(response.displayName()).isEqualTo("Employee");
        verify(identityRepository, never()).findByUserId(userId);
    }

    @Test
    void userManagerListingMasksContactsAndOmitsIdentityRecords() {
        when(userRepository.searchAccessible(companyId, null)).thenReturn(java.util.List.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getEmail()).thenReturn("employee@example.com");
        when(user.getPhone()).thenReturn("+966500000000");
        when(user.isMfaEnabled()).thenReturn(true);
        when(user.getDisplayName()).thenReturn("Employee");
        when(user.getUserType()).thenReturn(UserType.EMPLOYEE);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        com.ikal.ops.security.dto.UserResponse response = service.getUsers().getFirst();

        assertThat(response.email()).isNull();
        assertThat(response.phone()).isNull();
        assertThat(response.maskedEmail()).isEqualTo("e***@example.com");
        assertThat(response.maskedPhone()).isEqualTo("********0000");
        assertThat(response.mfaEnabled()).isTrue();
        assertThat(response.identities()).isEmpty();
        assertThat(response.roleCodes()).isEmpty();
        verify(identityRepository, never()).findByUserId(userId);
    }

    @Test
    void rejectsUserManagementBeforeRepositoryAccessWhenPermissionIsMissing() {
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.user.manage", RequiredScope.ikalCompany(companyId));
        CreateUserRequest request = new CreateUserRequest(companyId, "user@example.com", "User", null,
                UserType.INTERNAL, LoginProvider.GOOGLE, "google-subject", true);

        assertThatThrownBy(() -> service.createUser(request))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(userRepository, never()).existsByEmailIgnoreCaseAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any());
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDuplicateEmailBeforeCreatingIdentity() {
        CreateUserRequest request = new CreateUserRequest(companyId, " USER@EXAMPLE.COM ", "User", null,
                UserType.INTERNAL, LoginProvider.GOOGLE, "google-subject", true);
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(request)).isInstanceOf(BusinessRuleException.class);
        verify(identityRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void auditsSuccessfulAdministrativeUserCreation() {
        CurrentUser actor = currentUserResolver.currentUser();
        CreateUserRequest request = new CreateUserRequest(companyId, "user@example.com", "User", null,
                UserType.INTERNAL, LoginProvider.GOOGLE, "google-subject", true);
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("user@example.com")).thenReturn(false);
        when(identityRepository.findByProviderAndProviderSubject(LoginProvider.GOOGLE, "google-subject"))
                .thenReturn(Optional.empty());
        when(userRepository.save(org.mockito.ArgumentMatchers.any(AppUser.class))).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.createUser(request);

        verify(auditService).recordUserCreated(
                companyId, actor.userId(), userId, UserType.INTERNAL, "SECURITY_ADMIN");
    }

    @Test
    void updatesOnlyRequestedUserFieldsThroughDomainLifecycle() {
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.updateUser(userId, new UpdateUserRequest("Updated", "+966500000001", UserStatus.DISABLED, true));

        verify(user).changeDisplayName("Updated");
        verify(user).changePhone("+966500000001");
        verify(accountDisableService).disableUser(userId, "Disabled by user administrator");
        verify(user).enableMfa();
        verify(userRepository).save(user);
        verify(auditService).recordUserUpdated(
                companyId, actor.userId(), userId, Set.of("displayName", "phone", "status", "mfaEnabled"));
    }

    @Test
    void explicitDisableMethodUsesSecureAccountDisableFlow() {
        service.disableUser(userId, "Employment ended");

        verify(accountDisableService).disableUser(userId, "Employment ended");
        verify(userRepository, never()).findById(userId);
    }

    @Test
    void activateUserTransitionsDisabledAccountAndAuditsStatusOnly() {
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);
        when(userRepository.save(user)).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.activateUser(userId);

        verify(user).activate();
        verify(userRepository).save(user);
        verify(auditService).recordUserUpdated(companyId, actor.userId(), userId, List.of("status"));
    }

    @Test
    void activateUserIsIdempotentWhenAlreadyActive() {
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getId()).thenReturn(userId);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.activateUser(userId);

        verify(user, never()).activate();
        verify(userRepository, never()).save(user);
        verify(auditService, never()).recordUserUpdated(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updatesProfileMetadataWithoutChangingSecurityState() {
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.updateProfileMetadata(userId, "Updated Name", "+966 50 123 4567");

        verify(user).changeDisplayName("Updated Name");
        verify(user).changePhone("+966 50 123 4567");
        verify(user, never()).activate();
        verify(user, never()).disableMfa();
        verify(user, never()).enableMfa();
        verifyNoInteractions(accountDisableService);
        verify(userRoleRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(userAccessScopeRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(userRepository).save(user);
        verify(auditService).recordUserUpdated(
                companyId, actor.userId(), userId, Set.of("displayName", "phone"));
    }

    @Test
    void updatesDisplayNameAndPhoneIndependently() {
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.updateUserDisplayName(userId, "اسم المستخدم");
        service.updateUserPhone(userId, " ");

        verify(user).changeDisplayName("اسم المستخدم");
        verify(user).changePhone(" ");
        verify(userRepository, org.mockito.Mockito.times(2)).save(user);
        verify(auditService).recordUserUpdated(
                companyId, actor.userId(), userId, java.util.List.of("displayName"));
        verify(auditService).recordUserUpdated(
                companyId, actor.userId(), userId, java.util.List.of("phone"));
    }

    @Test
    void rejectsEmptyMetadataUpdateBeforeLookingUpUser() {
        assertThatThrownBy(() -> service.updateProfileMetadata(userId, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("At least one profile metadata field is required");
        verify(userRepository, never()).findAccessibleById(userId, companyId);
        verifyNoInteractions(auditService);
    }

    @Test
    void profileMetadataUpdateDoesNotRevealOutOfCompanyUser() {
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUserDisplayName(userId, "Updated"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void roleAssignmentIsTenantScopedAndIdempotent() {
        UUID roleId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(role.getStatus()).thenReturn(RoleStatus.ACTIVE);
        when(userRoleRepository.existsByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId)).thenReturn(true);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.assignRole(userId, new AssignRoleRequest(roleId));

        verify(userRoleRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordRoleAssigned(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void assignsActiveCompanyRoleToUser() {
        UUID roleId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(role.getStatus()).thenReturn(RoleStatus.ACTIVE);
        when(userRoleRepository.existsByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId)).thenReturn(false);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.assignRole(userId, new AssignRoleRequest(roleId));

        org.mockito.ArgumentCaptor<com.ikal.ops.security.domain.UserRole> captor =
                org.mockito.ArgumentCaptor.forClass(com.ikal.ops.security.domain.UserRole.class);
        verify(userRoleRepository).save(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getUserId()).isEqualTo(userId);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getRoleId()).isEqualTo(roleId);
        verify(auditService).recordRoleAssigned(companyId, actor.userId(), userId, roleId);
    }

    @Test
    void reassigningRemovedRoleRestoresHistoricalAssignment() {
        UUID roleId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UserRole removed = org.mockito.Mockito.mock(UserRole.class);
        when(currentUserResolver.currentUser()).thenReturn(
                new CurrentUser(actorId, companyId, "admin", Set.of("security.user.manage"), Set.of()));
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(role.getStatus()).thenReturn(RoleStatus.ACTIVE);
        when(userRoleRepository.existsByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId)).thenReturn(false);
        when(userRoleRepository.findByUserIdAndRoleId(userId, roleId)).thenReturn(Optional.of(removed));
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.assignRole(userId, new AssignRoleRequest(roleId));

        verify(removed).restore(actorId);
        verify(userRoleRepository).save(removed);
        verify(auditService).recordRoleAssigned(companyId, actorId, userId, roleId);
    }

    @Test
    void rejectsInactiveRoleAssignment() {
        UUID roleId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getStatus()).thenReturn(RoleStatus.INACTIVE);

        assertThatThrownBy(() -> service.assignRole(userId, new AssignRoleRequest(roleId)))
                .isInstanceOf(BusinessRuleException.class);
        verify(userRoleRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordRoleAssigned(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void bulkRoleAssignmentDeduplicatesRoleIds() {
        UUID roleId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(role.getStatus()).thenReturn(RoleStatus.ACTIVE);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.assignRoles(userId, java.util.List.of(roleId, roleId));

        verify(roleRepository).findAccessibleById(roleId, companyId);
        verify(userRoleRepository).save(org.mockito.ArgumentMatchers.any());
        verify(auditService).recordRoleAssigned(companyId, actor.userId(), userId, roleId);
    }

    @Test
    void rejectsEmptyBulkRoleAssignmentBeforeUserLookup() {
        assertThatThrownBy(() -> service.assignRoles(userId, java.util.List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(userRepository, never()).findAccessibleById(userId, companyId);
    }

    @Test
    void softRemovesRoleAssignmentWithAuthenticatedActor() {
        UUID roleId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UserRole assignment = org.mockito.Mockito.mock(UserRole.class);
        when(currentUserResolver.currentUser()).thenReturn(
                new CurrentUser(actorId, companyId, "admin", Set.of("security.user.manage"), Set.of()));
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(userRoleRepository.findByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId))
                .thenReturn(Optional.of(assignment));
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.removeRole(userId, roleId);

        verify(assignment).markDeleted(actorId);
        verify(userRoleRepository).save(assignment);
        verify(auditService).recordRoleRemoved(companyId, actorId, userId, roleId);
    }

    @Test
    void removingAbsentAssignmentIsIdempotent() {
        UUID roleId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(userRoleRepository.findByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.removeRole(userId, roleId);

        verify(userRoleRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void bulkRoleRemovalDeduplicatesIds() {
        UUID roleId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(role.getId()).thenReturn(roleId);
        when(userRoleRepository.findByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.removeRoles(userId, java.util.List.of(roleId, roleId));

        verify(roleRepository).findAccessibleById(roleId, companyId);
        verify(userRoleRepository).findByUserIdAndRoleIdAndDeletedAtIsNull(userId, roleId);
    }

    @Test
    void roleRemovalRejectsRoleOutsideAuthenticatedCompany() {
        UUID roleId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeRole(userId, roleId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(userRoleRepository, never()).findByUserIdAndRoleIdAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void scopeAssignmentRejectsScopeOutsideAdministratorsCompany() {
        UUID scopeId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignScope(userId, new AssignScopeRequest(scopeId)))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(userAccessScopeRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordScopeAssigned(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsRoleAndScopeAssignmentsToDisabledAccounts() {
        UUID assignmentId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThatThrownBy(() -> service.assignRole(userId, new AssignRoleRequest(assignmentId)))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class)
                .hasMessageContaining("active accounts");
        assertThatThrownBy(() -> service.assignScope(userId, new AssignScopeRequest(assignmentId)))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class)
                .hasMessageContaining("active accounts");

        verify(roleRepository, never()).findAccessibleById(assignmentId, companyId);
        verify(accessScopeRepository, never()).findAccessibleById(assignmentId, companyId);
        verify(userRoleRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(userAccessScopeRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsScopeAssignmentBeforeUserLookupWhenManagePermissionIsMissing() {
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.scope.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.assignScope(
                        userId, new AssignScopeRequest(UUID.randomUUID())))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(userRepository, never()).findAccessibleById(userId, companyId);
        verify(accessScopeRepository, never()).findAccessibleById(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(userAccessScopeRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordScopeAssigned(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void assignsCompanyScopeToUser() {
        UUID scopeId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(userAccessScopeRepository.existsByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId))
                .thenReturn(false);
        service.assignScope(userId, new AssignScopeRequest(scopeId));

        org.mockito.ArgumentCaptor<com.ikal.ops.security.domain.UserAccessScope> captor =
                org.mockito.ArgumentCaptor.forClass(com.ikal.ops.security.domain.UserAccessScope.class);
        verify(userAccessScopeRepository).save(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getUserId()).isEqualTo(userId);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getAccessScopeId()).isEqualTo(scopeId);
        verify(auditService).recordScopeAssigned(companyId, actor.userId(), userId, scopeId);
    }

    @Test
    void existingActiveScopeAssignmentIsIdempotent() {
        UUID scopeId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(userAccessScopeRepository.existsByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId))
                .thenReturn(true);
        service.assignScope(userId, new AssignScopeRequest(scopeId));

        verify(userAccessScopeRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordScopeAssigned(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void reassigningRemovedScopeRestoresHistoricalAssignment() {
        UUID scopeId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        com.ikal.ops.security.domain.UserAccessScope removed =
                org.mockito.Mockito.mock(com.ikal.ops.security.domain.UserAccessScope.class);
        when(currentUserResolver.currentUser()).thenReturn(
                new CurrentUser(actorId, companyId, "admin", Set.of("security.scope.manage"), Set.of()));
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(userAccessScopeRepository.existsByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId))
                .thenReturn(false);
        when(userAccessScopeRepository.findByUserIdAndAccessScopeId(userId, scopeId))
                .thenReturn(Optional.of(removed));

        service.assignScope(userId, new AssignScopeRequest(scopeId));

        verify(removed).restore(actorId);
        verify(userAccessScopeRepository).save(removed);
        verify(auditService).recordScopeAssigned(companyId, actorId, userId, scopeId);
    }

    @Test
    void bulkScopeAssignmentDeduplicatesScopeIds() {
        UUID scopeId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.assignScopes(userId, java.util.List.of(scopeId, scopeId));

        verify(accessScopeRepository).findAccessibleById(scopeId, companyId);
        verify(userAccessScopeRepository).save(org.mockito.ArgumentMatchers.any());
        verify(auditService).recordScopeAssigned(companyId, actor.userId(), userId, scopeId);
    }

    @Test
    void rejectsEmptyBulkScopeAssignmentBeforeUserLookup() {
        assertThatThrownBy(() -> service.assignScopes(userId, java.util.List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(userRepository, never()).findAccessibleById(userId, companyId);
    }

    @Test
    void softRemovesScopeAssignmentWithAuthenticatedActor() {
        UUID scopeId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        com.ikal.ops.security.domain.UserAccessScope assignment =
                org.mockito.Mockito.mock(com.ikal.ops.security.domain.UserAccessScope.class);
        when(currentUserResolver.currentUser()).thenReturn(
                new CurrentUser(actorId, companyId, "admin", Set.of("security.scope.manage"), Set.of()));
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(userAccessScopeRepository.findByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId))
                .thenReturn(Optional.of(assignment));
        service.removeScope(userId, scopeId);

        verify(assignment).markDeleted(actorId);
        verify(userAccessScopeRepository).save(assignment);
        verify(auditService).recordScopeRemoved(companyId, actorId, userId, scopeId);
    }

    @Test
    void removingAbsentScopeAssignmentIsIdempotent() {
        UUID scopeId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(userAccessScopeRepository.findByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.removeScope(userId, scopeId);

        verify(userAccessScopeRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void bulkScopeRemovalDeduplicatesIds() {
        UUID scopeId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.of(scope));
        when(scope.getId()).thenReturn(scopeId);
        when(userAccessScopeRepository.findByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId))
                .thenReturn(Optional.empty());
        when(identityRepository.findByUserId(userId)).thenReturn(java.util.List.of());

        service.removeScopes(userId, java.util.List.of(scopeId, scopeId));

        verify(accessScopeRepository).findAccessibleById(scopeId, companyId);
        verify(userAccessScopeRepository).findByUserIdAndAccessScopeIdAndDeletedAtIsNull(userId, scopeId);
    }

    @Test
    void scopeRemovalRejectsScopeOutsideAuthenticatedCompany() {
        UUID scopeId = UUID.randomUUID();
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.of(user));
        when(accessScopeRepository.findAccessibleById(scopeId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeScope(userId, scopeId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(userAccessScopeRepository, never()).findByUserIdAndAccessScopeIdAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsEmptyBulkScopeRemovalBeforeUserLookup() {
        assertThatThrownBy(() -> service.removeScopes(userId, java.util.List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(userRepository, never()).findAccessibleById(userId, companyId);
    }

    @Test
    void rejectsScopeRemovalBeforeAssignmentLookupWhenManagePermissionIsMissing() {
        UUID scopeId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.scope.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.removeScope(userId, scopeId))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(userRepository, never()).findAccessibleById(userId, companyId);
        verify(accessScopeRepository, never()).findAccessibleById(scopeId, companyId);
        verify(userAccessScopeRepository, never()).findByUserIdAndAccessScopeIdAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void concealsUsersOutsideAuthenticatedCompany() {
        when(userRepository.findAccessibleById(userId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUser(userId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void directoryProjectionIncludesLastLoginSessionCountAndAssignedRoles() {
        Instant lastLogin = Instant.parse("2026-01-01T00:00:00Z");
        UUID roleId = UUID.randomUUID();
        UserRole assignment = new UserRole(userId, roleId);
        Role assigned = new Role(companyId, "system.admin", "System Admin", null);
        com.ikal.ops.security.repository.RefreshTokenRepository tokens =
                org.mockito.Mockito.mock(com.ikal.ops.security.repository.RefreshTokenRepository.class);
        service = new UserAdminService(currentUserResolver, userRepository, identityRepository,
                roleRepository, userRoleRepository, accessScopeRepository, userAccessScopeRepository,
                accountDisableService, permissionService, auditService, tokens,
                Clock.fixed(lastLogin, ZoneOffset.UTC));
        when(userRepository.searchAccessible(companyId, null)).thenReturn(java.util.List.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getIkalCompanyId()).thenReturn(companyId);
        when(user.getDisplayName()).thenReturn("Admin");
        when(user.getUserType()).thenReturn(UserType.INTERNAL);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getLastLoginAt()).thenReturn(lastLogin);
        when(user.getLoginLockedUntil()).thenReturn(null);
        when(user.isMfaEnabled()).thenReturn(true);
        when(userRoleRepository.findByUserId(userId)).thenReturn(java.util.List.of(assignment));
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(assigned));
        when(tokens.findByUserIdAndRevokedAtIsNull(userId))
                .thenReturn(java.util.List.of(org.mockito.Mockito.mock(
                        com.ikal.ops.security.domain.RefreshToken.class)));

        com.ikal.ops.security.dto.UserResponse response = service.getUsers().getFirst();

        assertThat(response.lastLoginAt()).isEqualTo(lastLogin);
        assertThat(response.accountLocked()).isFalse();
        assertThat(response.activeSessionCount()).isEqualTo(1);
        assertThat(response.roleCodes()).containsExactly("system.admin");
    }
}
