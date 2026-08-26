package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.repository.PermissionRepository;
import com.ikal.ops.security.repository.RolePermissionRepository;
import com.ikal.ops.security.repository.RoleRepository;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RolePermissionAssignmentPolicyTest {

    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private RoleRepository roleRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private RolePermissionRepository rolePermissionRepository;
    @Mock private PermissionRepository permissionRepository;

    private UUID companyId;
    private UUID roleId;
    private RoleService service;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        roleId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                UUID.randomUUID(), companyId, "admin", Set.of("security.role.manage"), Set.of()));
        service = new RoleService(
                currentUserResolver,
                roleRepository,
                permissionService,
                auditService,
                rolePermissionRepository,
                permissionRepository);
    }

    @Test
    void rejectsHrPermissionOnSystemAdminBeforePersisting() {
        UUID permissionId = UUID.randomUUID();
        Role role = new Role(companyId, "system.admin", "System Admin", null);
        Permission hr = new Permission("hr.employee.manage", "hr", "employee", "manage");
        when(roleRepository.findAccessibleById(roleId, companyId)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(permissionId)).thenReturn(Optional.of(hr));

        assertThatThrownBy(() -> service.assignPermission(roleId, permissionId))
                .isInstanceOf(BusinessRuleException.class);
        verify(rolePermissionRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService, never()).recordRoleChange(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }
}
