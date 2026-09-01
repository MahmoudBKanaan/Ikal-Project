package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.domain.RolePermission;
import com.ikal.ops.security.repository.PermissionRepository;
import com.ikal.ops.security.repository.RolePermissionRepository;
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
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class RolePermissionLifecycleServiceTest {

    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private RoleRepository roleRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private RolePermissionRepository rolePermissionRepository;
    @Mock private PermissionRepository permissionRepository;
    @Mock private RolePermission storedAssignment;

    private UUID companyId;
    private UUID roleId;
    private UUID permissionId;
    private CurrentUser actor;
    private Role role;
    private Permission permission;
    private RoleService service;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        roleId = UUID.randomUUID();
        permissionId = UUID.randomUUID();
        actor = new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("security.role.manage"), Set.of());
        role = new Role(companyId, "operations.manager", "Operations Manager", null);
        permission = new Permission("orders.order.read", "orders", "order", "read");
        when(currentUserResolver.currentUser()).thenReturn(actor);
        service = new RoleService(
                currentUserResolver,
                roleRepository,
                permissionService,
                auditService,
                rolePermissionRepository,
                permissionRepository);
    }

    @Test
    void assignsPermissionWithinTenantAndReturnsTheAuthoritativeRoleDetail() {
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(permissionId)).thenReturn(Optional.of(permission));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(roleId, permissionId)).thenReturn(false);
        when(storedAssignment.getPermissionId()).thenReturn(permissionId);
        when(rolePermissionRepository.findByRoleId(roleId)).thenReturn(List.of(storedAssignment));

        assertThat(service.assignPermission(roleId, permissionId).permissions())
                .extracting(response -> response.code())
                .containsExactly("orders.order.read");

        ArgumentCaptor<RolePermission> assignment = ArgumentCaptor.forClass(RolePermission.class);
        verify(rolePermissionRepository).save(assignment.capture());
        assertThat(assignment.getValue().getRoleId()).isEqualTo(roleId);
        assertThat(assignment.getValue().getPermissionId()).isEqualTo(permissionId);
        verify(auditService).recordRoleChange(null, roleId, "role.permission.assigned");
    }

    @Test
    void duplicateAssignmentIsIdempotentAndDoesNotCreateASecondAuditEvent() {
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(permissionId)).thenReturn(Optional.of(permission));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(roleId, permissionId)).thenReturn(true);
        when(storedAssignment.getPermissionId()).thenReturn(permissionId);
        when(rolePermissionRepository.findByRoleId(roleId)).thenReturn(List.of(storedAssignment));

        assertThat(service.assignPermission(roleId, permissionId).permissions()).hasSize(1);

        verify(rolePermissionRepository, never()).save(any());
        verify(auditService, never()).recordRoleChange(null, roleId, "role.permission.assigned");
    }

    @Test
    void removesExistingPermissionAndReturnsTheUpdatedRoleDetail() {
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(roleId, permissionId)).thenReturn(true);
        when(rolePermissionRepository.findByRoleId(roleId)).thenReturn(List.of());

        assertThat(service.removePermission(roleId, permissionId).permissions()).isEmpty();

        verify(rolePermissionRepository).deleteByRoleIdAndPermissionId(roleId, permissionId);
        verify(auditService).recordRoleChange(null, roleId, "role.permission.removed");
    }

    @Test
    void missingManagePermissionFailsBeforeRoleOrPermissionLookup() {
        org.mockito.Mockito.doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.role.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.assignPermission(roleId, permissionId))
                .isInstanceOf(AccessDeniedException.class);

        verify(roleRepository, never()).findAccessibleById(any(), any());
        verify(permissionRepository, never()).findById(any());
        verify(rolePermissionRepository, never()).save(any());
        verify(auditService, never()).recordRoleChange(any(), any(), any());
    }

    @Test
    void roleOutsideAuthenticatedTenantIsConcealedBeforePermissionLookup() {
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignPermission(roleId, permissionId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(permissionRepository, never()).findById(any());
        verify(rolePermissionRepository, never()).save(any());
        verify(rolePermissionRepository, never()).deleteByRoleIdAndPermissionId(any(), any());
        verify(auditService, never()).recordRoleChange(any(), any(), any());
    }

    @Test
    void unknownPermissionFailsClosedWithoutPersistenceOrAudit() {
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(permissionId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignPermission(roleId, permissionId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(rolePermissionRepository, never()).save(any());
        verify(auditService, never()).recordRoleChange(any(), any(), any());
    }

    @Test
    void removingMissingAssignmentFailsClosedWithoutDeleteOrAudit() {
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(rolePermissionRepository.existsByRoleIdAndPermissionId(roleId, permissionId)).thenReturn(false);

        assertThatThrownBy(() -> service.removePermission(roleId, permissionId))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(rolePermissionRepository, never()).deleteByRoleIdAndPermissionId(any(), any());
        verify(auditService, never()).recordRoleChange(any(), any(), any());
    }

    @Test
    void permissionRemovalAlsoRequiresManagePermissionBeforeRoleLookup() {
        org.mockito.Mockito.doThrow(new AccessDeniedException("denied"))
                .when(permissionService)
                .require(actor, "security.role.manage", RequiredScope.ikalCompany(companyId));

        assertThatThrownBy(() -> service.removePermission(roleId, permissionId))
                .isInstanceOf(AccessDeniedException.class);

        verify(roleRepository, never()).findAccessibleById(any(), any());
        verify(rolePermissionRepository, never()).deleteByRoleIdAndPermissionId(any(), any());
        verify(auditService, never()).recordRoleChange(any(), any(), any());
    }
}
