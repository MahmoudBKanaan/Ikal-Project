package com.ikal.ops.security.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.domain.UserStatus;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.dto.UserResponse;
import com.ikal.ops.security.service.RoleService;
import com.ikal.ops.security.service.UserAdminService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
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
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new SecurityController(userAdminService, roleService, auditService))
                .build();
        objectMapper = new ObjectMapper();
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
    void createsUserThroughUserAdminService() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CreateUserRequest request = new CreateUserRequest(
                companyId, "oidc|123", "user@example.com", "Test User", "+966500000000");
        when(userAdminService.createUser(any(CreateUserRequest.class))).thenReturn(user(userId, companyId));

        mockMvc.perform(post("/api/v1/security/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(userId.toString()));

        verify(userAdminService).createUser(eq(request));
        verify(auditService).recordSensitiveWrite("security_user", userId);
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
        verify(auditService).recordSensitiveWrite("security_user", userId);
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
        verify(auditService).recordRoleChange(userId, roleRequest.roleId(), "user.role.assigned");
        verify(userAdminService).assignScope(userId, scopeRequest);
        verify(auditService).recordScopeChange(userId, scopeRequest.accessScopeId(), "user.scope.assigned");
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
        verify(auditService).recordRoleChange(null, roleId, "role.created");
    }

    private static UserResponse user(UUID userId, UUID companyId) {
        return new UserResponse(
                userId,
                companyId,
                "oidc|123",
                "user@example.com",
                "+966500000000",
                "Test User",
                UserStatus.ACTIVE,
                true);
    }
}
