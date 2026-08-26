package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.UpdateRoleRequest;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.repository.RoleRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private RoleRepository roleRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private Role storedRole;

    private UUID companyId;
    private RoleService service;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("security.role.manage"), Set.of()));
        service = new RoleService(currentUserResolver, roleRepository, permissionService,
                auditService);
    }

    @Test
    void listsOnlyRolesAccessibleWithinAuthenticatedCompany() {
        Role role = new Role(companyId, "operations.manager", "Operations Manager", "مدير العمليات");
        when(roleRepository.searchAccessible(companyId, null)).thenReturn(List.of(role));

        assertThat(service.getRoles())
                .singleElement()
                .satisfies(response -> {
                    assertThat(response.ikalCompanyId()).isEqualTo(companyId);
                    assertThat(response.code()).isEqualTo("operations.manager");
                    assertThat(response.nameEn()).isEqualTo("Operations Manager");
                });
        verify(roleRepository).searchAccessible(companyId, null);
    }

    @Test
    void createsDatabaseRoleWithNormalizedStableCode() {
        CreateRoleRequest request = new CreateRoleRequest(
                companyId, "  OPERATIONS.MANAGER  ", " Operations Manager ", "مدير العمليات");
        when(roleRepository.findByIkalCompanyIdAndCode(companyId, "operations.manager"))
                .thenReturn(Optional.empty());
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.createRole(request).code()).isEqualTo("operations.manager");

        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository).save(captor.capture());
        assertThat(captor.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(captor.getValue().getNameEn()).isEqualTo("Operations Manager");
        verify(auditService).recordRoleChange(null, captor.getValue().getId(), "role.created");
    }

    @Test
    void rejectsDuplicateCodeWithinCompany() {
        CreateRoleRequest request = new CreateRoleRequest(companyId, "SYSTEM.ADMIN", "Admin", null);
        when(roleRepository.findByIkalCompanyIdAndCode(companyId, "system.admin"))
                .thenReturn(Optional.of(new Role(companyId, "system.admin", "System Admin", null)));

        assertThatThrownBy(() -> service.createRole(request))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(error -> assertThat(((BusinessRuleException) error).resolvedMessageKey())
                        .isEqualTo("business.duplicate.code"));
        verify(roleRepository, never()).save(any());
    }

    @Test
    void rejectsCallerSuppliedCompanyOutsideAuthenticatedTenant() {
        CreateRoleRequest request = new CreateRoleRequest(
                UUID.randomUUID(), "operations.manager", "Operations Manager", null);

        assertThatThrownBy(() -> service.createRole(request))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(roleRepository, never()).findByIkalCompanyIdAndCode(any(), any());
        verify(roleRepository, never()).save(any());
    }

    @Test
    void rejectsRoleCreationBeforeRepositoryAccessWhenManagePermissionIsMissing() {
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.role.manage", RequiredScope.ikalCompany(companyId));
        CreateRoleRequest request = new CreateRoleRequest(
                companyId, "operations.manager", "Operations Manager", null);

        assertThatThrownBy(() -> service.createRole(request))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(roleRepository, never()).findByIkalCompanyIdAndCode(any(), any());
        verify(roleRepository, never()).save(any());
    }

    @Test
    void rejectsRoleUpdateBeforeTargetLookupWhenManagePermissionIsMissing() {
        UUID roleId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.role.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.updateRole(
                        roleId, new UpdateRoleRequest("Updated", null, null, null)))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(roleRepository, never()).findAccessibleById(roleId, companyId);
        verify(roleRepository, never()).save(any());
    }

    @Test
    void updatesRoleNamesWithoutChangingStableCode() {
        UUID roleId = UUID.randomUUID();
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(storedRole));
        when(storedRole.getNameAr()).thenReturn("الاسم القديم");
        when(roleRepository.save(storedRole)).thenReturn(storedRole);

        service.updateRole(roleId, new UpdateRoleRequest("Operations Lead", null, null, null));

        verify(storedRole).rename("Operations Lead", "الاسم القديم");
        verify(roleRepository).save(storedRole);
        verify(auditService).recordRoleChange(null, storedRole.getId(), "role.updated");
        verify(storedRole, never()).activate();
        verify(storedRole, never()).deactivate(any());
    }

    @Test
    void deactivatesRoleOnlyWithAuditReason() {
        UUID roleId = UUID.randomUUID();
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(storedRole));

        assertThatThrownBy(() -> service.updateRole(
                        roleId, new UpdateRoleRequest(null, null, RoleStatus.INACTIVE, " ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("statusReason is required when deactivating a role");
        verify(roleRepository, never()).save(any());
    }

    @Test
    void rejectsUpdatingRoleOutsideAuthenticatedCompany() {
        UUID roleId = UUID.randomUUID();
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateRole(
                        roleId, new UpdateRoleRequest("Updated", null, null, null)))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(roleRepository, never()).save(any());
    }

    @Test
    void activateRoleIsIdempotentWhenAlreadyActive() {
        UUID roleId = UUID.randomUUID();
        Role role = new Role(companyId, "operations.manager", "Operations Manager", null);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));

        assertThat(service.activateRole(roleId).status()).isEqualTo(RoleStatus.ACTIVE);

        verify(roleRepository, never()).save(any());
        verify(auditService, never()).recordRoleChange(any(), any(), org.mockito.ArgumentMatchers.eq("role.activated"));
    }

    @Test
    void activateRoleTransitionsInactiveRoleAndAudits() {
        UUID roleId = UUID.randomUUID();
        Role role = new Role(companyId, "operations.manager", "Operations Manager", null);
        role.deactivate("paused");
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(roleRepository.save(role)).thenReturn(role);

        assertThat(service.activateRole(roleId).status()).isEqualTo(RoleStatus.ACTIVE);

        verify(roleRepository).save(role);
        verify(auditService).recordRoleChange(null, role.getId(), "role.activated");
    }

    @Test
    void deactivateRoleIsIdempotentWhenAlreadyInactive() {
        UUID roleId = UUID.randomUUID();
        Role role = new Role(companyId, "operations.manager", "Operations Manager", null);
        role.deactivate("paused");
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));

        assertThat(service.deactivateRole(roleId).status()).isEqualTo(RoleStatus.INACTIVE);

        verify(roleRepository, never()).save(any());
        verify(auditService, never()).recordRoleChange(any(), any(), org.mockito.ArgumentMatchers.eq("role.deactivated"));
    }

    @Test
    void deactivateRoleTransitionsActiveRoleAndAudits() {
        UUID roleId = UUID.randomUUID();
        Role role = new Role(companyId, "operations.manager", "Operations Manager", null);
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(roleRepository.save(role)).thenReturn(role);

        assertThat(service.deactivateRole(roleId).status()).isEqualTo(RoleStatus.INACTIVE);

        verify(roleRepository).save(role);
        verify(auditService).recordRoleChange(null, role.getId(), "role.deactivated");
    }

    @Test
    void rejectsRoleActivateBeforeTargetLookupWhenManagePermissionIsMissing() {
        UUID roleId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.role.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.activateRole(roleId))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(roleRepository, never()).findAccessibleById(roleId, companyId);
        verify(roleRepository, never()).save(any());
    }
}
