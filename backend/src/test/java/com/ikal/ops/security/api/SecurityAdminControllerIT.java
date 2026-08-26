package com.ikal.ops.security.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.SecurityWebMvcConfig;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.PermissionResponse;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.UpdateRoleRequest;
import com.ikal.ops.security.dto.RevokeSessionsResponse;
import com.ikal.ops.security.dto.UserResponse;
import com.ikal.ops.security.dto.UserSessionResponse;
import com.ikal.ops.security.service.InternalUserCreationService;
import com.ikal.ops.security.service.RoleService;
import com.ikal.ops.security.service.SessionRevocationService;
import com.ikal.ops.security.service.UserAdminService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
        controllers = SecurityController.class,
        excludeAutoConfiguration = {
                SecurityAutoConfiguration.class,
                SecurityFilterAutoConfiguration.class,
                OAuth2ResourceServerAutoConfiguration.class
        })
@AutoConfigureMockMvc(addFilters = false)
@Import({CurrentUserMethodArgumentResolver.class, SecurityWebMvcConfig.class})
@ContextConfiguration(classes = SecurityController.class)
class SecurityAdminControllerIT {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private UserAdminService userAdminService;
    @MockitoBean private RoleService roleService;
    @MockitoBean private AuditService auditService;
    @MockitoBean private InternalUserCreationService internalUserCreationService;
    @MockitoBean private PermissionService permissionService;
    @MockitoBean private SessionRevocationService sessionRevocationService;
    @MockitoBean private CurrentUserResolver currentUserResolver;

    private CurrentUser admin;

    @BeforeEach
    void resolveAuthenticatedAdmin() {
        admin = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "security-admin-subject",
                Set.of("security.user.manage", "security.role.manage",
                        "security.scope.manage", "security.permission.read"),
                Set.of());
        when(currentUserResolver.currentUser()).thenReturn(admin);
    }

    @Test
    void listsUsersThroughRealRouteEnvelopeAndCurrentUserResolution() throws Exception {
        UUID userId = UUID.randomUUID();
        when(userAdminService.getUsers()).thenReturn(List.of(user(userId, admin.ikalCompanyId())));

        mockMvc.perform(get("/api/v1/security/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(userId.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").value(admin.ikalCompanyId().toString()))
                .andExpect(jsonPath("$.meta.requestId").isNotEmpty());

        verify(currentUserResolver).currentUser();
        verify(userAdminService).getUsers();
    }

    @Test
    void readsDetailActivatesAndListsSessionsOnCanonicalUserLifecycleRoutes() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UserResponse response = user(userId, admin.ikalCompanyId());
        java.time.Instant issued = java.time.Instant.parse("2026-01-01T00:00:00Z");
        when(userAdminService.getUser(userId)).thenReturn(response);
        when(userAdminService.activateUser(userId)).thenReturn(response);
        when(sessionRevocationService.listSessions(userId))
                .thenReturn(List.of(new UserSessionResponse(
                        sessionId, issued, issued.plusSeconds(3600), null, true)));
        when(sessionRevocationService.revokeAll(userId))
                .thenReturn(new RevokeSessionsResponse(1, issued));

        mockMvc.perform(get("/api/v1/security/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()));
        mockMvc.perform(post("/api/v1/security/users/{id}/activate", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        mockMvc.perform(get("/api/v1/security/users/{id}/sessions", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(sessionId.toString()))
                .andExpect(jsonPath("$.data[0].tokenHash").doesNotExist());
        mockMvc.perform(post("/api/v1/security/users/{userId}/sessions/revoke-all", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.revokedRefreshTokens").value(1));

        verify(userAdminService, times(3)).getUser(userId);
        verify(userAdminService).activateUser(userId);
        verify(sessionRevocationService).listSessions(userId);
        verify(sessionRevocationService).revokeAll(userId);
    }

    @Test
    void assignsRoleAndScopeWithRealJsonBindingAndAuditHooks() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();
        UserResponse response = user(userId, admin.ikalCompanyId());
        when(userAdminService.assignRole(eq(userId), any(AssignRoleRequest.class))).thenReturn(response);
        when(userAdminService.assignScope(eq(userId), any(AssignScopeRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/security/users/{userId}/roles", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":\"" + roleId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()));

        mockMvc.perform(post("/api/v1/security/users/{userId}/scopes", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessScopeId\":\"" + accessScopeId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()));

        verify(userAdminService).assignRole(userId, new AssignRoleRequest(roleId));
        verify(auditService, never()).recordRoleChange(userId, roleId, "user.role.assigned");
        verify(userAdminService).assignScope(userId, new AssignScopeRequest(accessScopeId));
        verify(auditService, never()).recordScopeChange(userId, accessScopeId, "user.scope.assigned");
    }

    @Test
    void listsPermissionsAndUpdatesRoleWithAuthenticatedAdmin() throws Exception {
        UUID permissionId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        PermissionResponse permission = new PermissionResponse(
                permissionId, "security.user.manage", "security", "user", "manage",
                "Manage users", "إدارة المستخدمين");
        RoleResponse role = new RoleResponse(
                roleId, admin.ikalCompanyId(), "operations.manager",
                "Operations Manager", "مدير العمليات", RoleStatus.ACTIVE);
        when(permissionService.listPermissions(admin)).thenReturn(List.of(permission));
        when(roleService.updateRole(eq(roleId), any(UpdateRoleRequest.class))).thenReturn(role);

        mockMvc.perform(get("/api/v1/security/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("security.user.manage"));

        mockMvc.perform(patch("/api/v1/security/roles/{id}", roleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nameEn":"Operations Manager","nameAr":"مدير العمليات","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(roleId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(permissionService).listPermissions(admin);
        verify(roleService).updateRole(eq(roleId), any(UpdateRoleRequest.class));
        verify(auditService, never()).recordRoleChange(null, roleId, "role.updated");
    }

    @Test
    void rejectsInvalidAdminPayloadsBeforeServicesOrAuditAreCalled() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/security/users/{userId}/roles", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":null}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/security/users/{userId}/scopes", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessScopeId\":null}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userAdminService);
        verify(auditService, never()).recordRoleChange(any(), any(), any());
        verify(auditService, never()).recordScopeChange(any(), any(), any());
    }

    private static UserResponse user(UUID userId, UUID companyId) {
        return new UserResponse(
                userId, companyId, "user@ikal.sa", "+966500000000", "Ikal User",
                UserType.INTERNAL, UserStatus.ACTIVE, false, List.of());
    }
}
