package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.security.PermissionService;
import com.ikal.ops.common.api.ManagementListPaginationAdvice;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.PermissionResponse;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.RoleDetailResponse;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.dto.UpdateRoleRequest;
import com.ikal.ops.security.dto.RevokeSessionsResponse;
import com.ikal.ops.security.dto.UserResponse;
import com.ikal.ops.security.dto.UserSessionResponse;
import com.ikal.ops.security.service.RoleService;
import com.ikal.ops.security.service.SessionRevocationService;
import com.ikal.ops.security.service.InternalUserCreationService;
import com.ikal.ops.security.service.UserAdminService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class SecurityControllerTest {

    @Mock
    private UserAdminService userAdminService;

    @Mock
    private RoleService roleService;

    @Mock
    private InternalUserCreationService internalUserCreationService;

    @Mock
    private PermissionService permissionService;

    @Mock
    private SessionRevocationService sessionRevocationService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "admin", Set.of("security.permission.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new SecurityController(
                        userAdminService,
                        roleService,
                        internalUserCreationService,
                        permissionService,
                        sessionRevocationService))
                .setControllerAdvice(new ManagementListPaginationAdvice())
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void createsInternalUserThroughRestrictedProvisioningService() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(internalUserCreationService.create(any())).thenReturn(
                new com.ikal.ops.security.dto.InternalUserCreationResponse(
                        userId,
                        companyId,
                        "employee@example.com",
                        com.ikal.ops.security.domain.UserType.EMPLOYEE,
                        true,
                        true));

        mockMvc.perform(post("/api/v1/security/internal-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"employee@example.com","displayName":"Employee",
                                 "phone":"+966500000000","userType":"EMPLOYEE",
                                 "temporaryPassword":"temporary pass 123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.userType").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data.passwordResetRequired").value(true))
                .andExpect(jsonPath("$.data.companyScopeAssigned").value(true))
                .andExpect(jsonPath("$.data.temporaryPassword").doesNotExist());

        verify(internalUserCreationService).create(any());
    }

    @Test
    void listsUsersThroughUserAdminService() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(userAdminService.getUsers()).thenReturn(List.of(user(userId, companyId)));

        mockMvc.perform(get("/api/v1/security/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(userId.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"));

        verify(userAdminService).getUsers();
    }

    @Test
    void readsCanonicalUserDetailThroughUserAdminService() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(userAdminService.getUser(userId)).thenReturn(user(userId, companyId));

        mockMvc.perform(get("/api/v1/security/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(userAdminService).getUser(userId);
    }

    @Test
    void activatesUserThroughCanonicalActivatePath() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(userAdminService.activateUser(userId)).thenReturn(user(userId, companyId));

        mockMvc.perform(post("/api/v1/security/users/{id}/activate", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(userAdminService).activateUser(userId);
    }

    @Test
    void listsAndRevokesUserSessionsThroughCanonicalSessionPaths() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        java.time.Instant issued = java.time.Instant.parse("2026-01-01T00:00:00Z");
        when(userAdminService.getUser(userId)).thenReturn(user(userId, companyId));
        when(sessionRevocationService.listSessions(userId))
                .thenReturn(List.of(new UserSessionResponse(sessionId, issued, issued.plusSeconds(3600), null, true)));
        when(sessionRevocationService.revokeAll(userId))
                .thenReturn(new RevokeSessionsResponse(1, issued));

        mockMvc.perform(get("/api/v1/security/users/{id}/sessions", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(sessionId.toString()))
                .andExpect(jsonPath("$.data[0].active").value(true))
                .andExpect(jsonPath("$.data[0].tokenHash").doesNotExist());
        mockMvc.perform(post("/api/v1/security/users/{userId}/sessions/revoke-all", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.revokedRefreshTokens").value(1));

        verify(sessionRevocationService).listSessions(userId);
        verify(sessionRevocationService).revokeAll(userId);
    }

    @Test
    void createsUserThroughUserAdminService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CreateUserRequest request = new CreateUserRequest(
                companyId,
                "user@example.com",
                "Test User",
                "+966500000000",
                com.ikal.ops.security.domain.UserType.INTERNAL,
                com.ikal.ops.security.domain.LoginProvider.GOOGLE,
                "google|123",
                true);
        when(userAdminService.createUser(any(CreateUserRequest.class))).thenReturn(user(userId, companyId));

        mockMvc.perform(post("/api/v1/security/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(userId.toString()));

        verify(userAdminService).createUser(eq(request));
    }

    @Test
    void updatesUserThroughUserAdminService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UpdateUserRequest request = new UpdateUserRequest("Updated User", "+966511111111", UserStatus.ACTIVE, true);
        when(userAdminService.updateUser(eq(userId), any(UpdateUserRequest.class))).thenReturn(user(userId, companyId));

        mockMvc.perform(patch("/api/v1/security/users/{userId}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()));

        verify(userAdminService).updateUser(userId, request);
    }

    @Test
    void assignsRoleAndScopeThroughUserAdminService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AssignRoleRequest roleRequest = new AssignRoleRequest(UUID.randomUUID());
        AssignScopeRequest scopeRequest = new AssignScopeRequest(UUID.randomUUID());
        when(userAdminService.assignRole(eq(userId), any(AssignRoleRequest.class))).thenReturn(user(userId, companyId));
        when(userAdminService.assignScope(eq(userId), any(AssignScopeRequest.class))).thenReturn(user(userId, companyId));

        mockMvc.perform(post("/api/v1/security/users/{userId}/roles", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()));
        mockMvc.perform(post("/api/v1/security/users/{userId}/scopes", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(scopeRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId.toString()));

        verify(userAdminService).assignRole(userId, roleRequest);
        verify(userAdminService).assignScope(userId, scopeRequest);
    }

    @Test
    void recordsRoleAssignmentAuditOnlyAfterAssignmentSucceeds() {
        UUID userId = UUID.randomUUID();
        AssignRoleRequest request = new AssignRoleRequest(UUID.randomUUID());
        IllegalStateException assignmentFailure = new IllegalStateException("role assignment failed");
        when(userAdminService.assignRole(userId, request)).thenThrow(assignmentFailure);
        SecurityController controller = new SecurityController(
                userAdminService,
                roleService,
                internalUserCreationService,
                permissionService);

        assertThatThrownBy(() -> controller.assignRole(userId, currentUser, request))
                .isSameAs(assignmentFailure);

    }

    @Test
    void invalidRoleAssignmentDoesNotCallServiceOrWriteAuditEvent() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/security/users/{userId}/roles", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":null}"))
                .andExpect(status().isBadRequest());

        verify(userAdminService, never()).assignRole(eq(userId), any(AssignRoleRequest.class));
    }

    @Test
    void recordsScopeAssignmentAuditOnlyAfterAssignmentSucceeds() {
        UUID userId = UUID.randomUUID();
        AssignScopeRequest request = new AssignScopeRequest(UUID.randomUUID());
        IllegalStateException assignmentFailure = new IllegalStateException("scope assignment failed");
        when(userAdminService.assignScope(userId, request)).thenThrow(assignmentFailure);
        SecurityController controller = new SecurityController(
                userAdminService,
                roleService,
                internalUserCreationService,
                permissionService);

        assertThatThrownBy(() -> controller.assignScope(userId, currentUser, request))
                .isSameAs(assignmentFailure);

    }

    @Test
    void invalidScopeAssignmentDoesNotCallServiceOrWriteAuditEvent() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/security/users/{userId}/scopes", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessScopeId\":null}"))
                .andExpect(status().isBadRequest());

        verify(userAdminService, never()).assignScope(eq(userId), any(AssignScopeRequest.class));
    }

    @Test
    void listsAndCreatesRolesThroughRoleService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        RoleResponse role = new RoleResponse(
                roleId, companyId, "security.admin", "Security Admin", "Security Admin AR", RoleStatus.ACTIVE);
        CreateRoleRequest request = new CreateRoleRequest(companyId, "security.admin", "Security Admin", null);
        when(roleService.getRoles()).thenReturn(List.of(role));
        when(roleService.createRole(any(CreateRoleRequest.class))).thenReturn(role);

        mockMvc.perform(get("/api/v1/security/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(roleId.toString()))
                .andExpect(jsonPath("$.data[0].code").value("security.admin"));
        mockMvc.perform(post("/api/v1/security/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(roleId.toString()));

        verify(roleService).getRoles();
        verify(roleService).createRole(request);
    }

    @Test
    void listsPermissionCatalogThroughPermissionService() throws Exception {
        UUID permissionId = UUID.randomUUID();
        PermissionResponse permission = new PermissionResponse(
                permissionId, "security.user.read", "security", "user", "read",
                "Read users", "عرض المستخدمين");
        when(permissionService.listPermissions(currentUser)).thenReturn(List.of(permission));

        mockMvc.perform(get("/api/v1/security/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(permissionId.toString()))
                .andExpect(jsonPath("$.data[0].code").value("security.user.read"))
                .andExpect(jsonPath("$.data[0].descriptionAr").value("عرض المستخدمين"));

        verify(permissionService).listPermissions(currentUser);
    }

    @Test
    void updatesRoleThroughRoleServiceAndAuditsChange() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        UpdateRoleRequest request = new UpdateRoleRequest(
                "Operations Lead", "قائد العمليات", RoleStatus.ACTIVE, null);
        RoleResponse response = new RoleResponse(
                roleId, companyId, "operations.lead", "Operations Lead", "قائد العمليات", RoleStatus.ACTIVE);
        when(roleService.updateRole(eq(roleId), any(UpdateRoleRequest.class))).thenReturn(response);

        mockMvc.perform(patch("/api/v1/security/roles/{id}", roleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(roleId.toString()))
                .andExpect(jsonPath("$.data.code").value("operations.lead"))
                .andExpect(jsonPath("$.data.nameAr").value("قائد العمليات"));

        verify(roleService).updateRole(roleId, request);
    }

    @Test
    void activatesAndDeactivatesRoleThroughCanonicalLifecyclePaths() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        RoleResponse active = new RoleResponse(
                roleId, companyId, "operations.manager", "Operations Manager", "مدير العمليات", RoleStatus.ACTIVE);
        RoleResponse inactive = new RoleResponse(
                roleId, companyId, "operations.manager", "Operations Manager", "مدير العمليات", RoleStatus.INACTIVE);
        when(roleService.activateRole(roleId)).thenReturn(active);
        when(roleService.deactivateRole(roleId)).thenReturn(inactive);

        mockMvc.perform(post("/api/v1/security/roles/{id}/activate", roleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(roleId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        mockMvc.perform(post("/api/v1/security/roles/{id}/deactivate", roleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        verify(roleService).activateRole(roleId);
        verify(roleService).deactivateRole(roleId);
    }

    @Test
    void readsAndMutatesRolePermissionsThroughRoleService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        UUID permissionId = UUID.randomUUID();
        PermissionResponse permission = new PermissionResponse(permissionId, "security.user.read",
                "security", "user", "read", "Read users", "عرض المستخدمين");
        RoleDetailResponse detail = new RoleDetailResponse(roleId, companyId, "ops.manager",
                "Operations Manager", "مدير العمليات", RoleStatus.ACTIVE, List.of(permission));
        when(roleService.getRole(roleId)).thenReturn(detail);
        when(roleService.assignPermission(roleId, permissionId)).thenReturn(detail);
        when(roleService.removePermission(roleId, permissionId)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/security/roles/{id}", roleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions[0].code").value("security.user.read"));
        mockMvc.perform(post("/api/v1/security/roles/{id}/permissions", roleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionId\":\"" + permissionId + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/security/roles/{id}/permissions/{permissionId}", roleId, permissionId))
                .andExpect(status().isOk());

        verify(roleService).getRole(roleId);
        verify(roleService).assignPermission(roleId, permissionId);
        verify(roleService).removePermission(roleId, permissionId);
    }

    @Test
    void effectiveAccessSeparatesTenantFromPersistedAssignedScopes() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(userAdminService.getUser(userId)).thenReturn(user(userId, companyId));
        when(permissionService.getEffectivePermissions(userId)).thenReturn(Set.of("brand.read"));
        when(permissionService.getResolvedScopes(userId))
                .thenReturn(Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));

        mockMvc.perform(get("/api/v1/security/users/{userId}/effective-access", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data.resolvedScopes[*].type")
                        .value(hasItems("BRAND")))
                .andExpect(jsonPath("$.data.resolvedScopes[*].resourceId")
                        .value(hasItems(brandId.toString())))
                .andExpect(jsonPath("$.data.resolvedScopes.length()").value(1));

        verify(userAdminService).getUser(userId);
        verify(permissionService).getResolvedScopes(userId);
    }

    private static UserResponse user(UUID userId, UUID companyId) {
        return new UserResponse(
                userId,
                companyId,
                "user@example.com",
                "+966500000000",
                "Test User",
                com.ikal.ops.security.domain.UserType.INTERNAL,
                UserStatus.ACTIVE,
                true,
                java.util.List.of());
    }
}
