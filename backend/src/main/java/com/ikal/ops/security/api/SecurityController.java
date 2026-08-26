package com.ikal.ops.security.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.AssignPermissionRequest;
import com.ikal.ops.security.dto.CreateInternalUserRequest;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.InternalUserCreationResponse;
import com.ikal.ops.security.dto.PermissionResponse;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.RoleDetailResponse;
import com.ikal.ops.security.dto.UpdateRoleRequest;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.dto.UserResponse;
import com.ikal.ops.security.dto.EffectiveAccessResponse;
import com.ikal.ops.security.dto.RevokeSessionsResponse;
import com.ikal.ops.security.dto.UserSessionResponse;
import com.ikal.ops.security.service.SessionRevocationService;
import com.ikal.ops.security.service.InternalUserCreationService;
import com.ikal.ops.security.service.RoleService;
import com.ikal.ops.security.service.UserAdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/security")
public class SecurityController {

    private final UserAdminService userAdminService;
    private final RoleService roleService;
    private final InternalUserCreationService internalUserCreationService;
    private final PermissionService permissionService;
    private final SessionRevocationService sessionRevocationService;

    @org.springframework.beans.factory.annotation.Autowired
    public SecurityController(
            UserAdminService userAdminService,
            RoleService roleService,
            InternalUserCreationService internalUserCreationService,
            PermissionService permissionService,
            SessionRevocationService sessionRevocationService) {
        this.userAdminService = userAdminService;
        this.roleService = roleService;
        this.internalUserCreationService = internalUserCreationService;
        this.permissionService = permissionService;
        this.sessionRevocationService = sessionRevocationService;
    }

    public SecurityController(
            UserAdminService userAdminService,
            RoleService roleService,
            InternalUserCreationService internalUserCreationService,
            PermissionService permissionService) {
        this.userAdminService = userAdminService;
        this.roleService = roleService;
        this.internalUserCreationService = internalUserCreationService;
        this.permissionService = permissionService;
        this.sessionRevocationService = null;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('security.user.read')")
    public ApiResponse<List<UserResponse>> getUsers(CurrentUser currentUser) {
        return success(userAdminService.getUsers());
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('security.user.read')")
    public ApiResponse<UserResponse> getUser(@PathVariable UUID id, CurrentUser currentUser) {
        return success(userAdminService.getUser(id));
    }

    @PostMapping("/users/{id}/activate")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<UserResponse> activateUser(@PathVariable UUID id, CurrentUser currentUser) {
        return success(userAdminService.activateUser(id));
    }

    @GetMapping("/users/{id}/sessions")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<List<UserSessionResponse>> listUserSessions(
            @PathVariable UUID id, CurrentUser currentUser) {
        if (sessionRevocationService == null) {
            throw new IllegalStateException("Session revocation service is unavailable");
        }
        userAdminService.getUser(id);
        return success(sessionRevocationService.listSessions(id));
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('security.user.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> createUser(
            CurrentUser currentUser, @Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userAdminService.createUser(request);
        return success(response);
    }

    @PostMapping("/internal-users")
    @PreAuthorize("hasAuthority('security.user.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InternalUserCreationResponse> createInternalUser(
            CurrentUser currentUser, @Valid @RequestBody CreateInternalUserRequest request) {
        InternalUserCreationResponse response = internalUserCreationService.create(request);
        return success(response);
    }

    @PatchMapping("/users/{userId}")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<UserResponse> updateUser(
            @PathVariable UUID userId,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateUserRequest request) {
        UserResponse response = userAdminService.updateUser(userId, request);
        return success(response);
    }

    @PostMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<UserResponse> assignRole(
            @PathVariable UUID userId,
            CurrentUser currentUser,
            @Valid @RequestBody AssignRoleRequest request) {
        UserResponse response = userAdminService.assignRole(userId, request);
        return success(response);
    }

    @PostMapping("/users/{userId}/scopes")
    @PreAuthorize("hasAuthority('security.scope.manage')")
    public ApiResponse<UserResponse> assignScope(
            @PathVariable UUID userId,
            CurrentUser currentUser,
            @Valid @RequestBody AssignScopeRequest request) {
        UserResponse response = userAdminService.assignScope(userId, request);
        return success(response);
    }

    @DeleteMapping("/users/{userId}/roles/{roleId}")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<UserResponse> removeRole(
            @PathVariable UUID userId, @PathVariable UUID roleId, CurrentUser currentUser) {
        return success(userAdminService.removeRole(userId, roleId));
    }

    @DeleteMapping("/users/{userId}/scopes/{scopeId}")
    @PreAuthorize("hasAuthority('security.scope.manage')")
    public ApiResponse<UserResponse> removeScope(
            @PathVariable UUID userId, @PathVariable UUID scopeId, CurrentUser currentUser) {
        return success(userAdminService.removeScope(userId, scopeId));
    }

    @GetMapping("/users/{userId}/effective-access")
    @PreAuthorize("hasAuthority('security.user.read')")
    public ApiResponse<EffectiveAccessResponse> effectiveAccess(
            @PathVariable UUID userId, CurrentUser currentUser) {
        UserResponse targetUser = userAdminService.getUser(userId);
        LinkedHashSet<ResolvedScope> effectiveScopes =
                new LinkedHashSet<>(permissionService.getResolvedScopes(userId));
        // Company and SELF are effective identity boundaries, not delegable parent scopes.
        // Include them in the preview without storing or implying descendant inheritance.
        effectiveScopes.add(new ResolvedScope(ScopeType.IKAL_COMPANY, targetUser.ikalCompanyId()));
        effectiveScopes.add(new ResolvedScope(ScopeType.SELF, targetUser.id()));
        return success(new EffectiveAccessResponse(
                userId,
                permissionService.getEffectivePermissions(userId),
                effectiveScopes));
    }

    @PostMapping("/users/{userId}/sessions/revoke-all")
    @PreAuthorize("hasAuthority('security.user.manage')")
    public ApiResponse<RevokeSessionsResponse> revokeSessions(
            @PathVariable UUID userId, CurrentUser currentUser) {
        if (sessionRevocationService == null) {
            throw new IllegalStateException("Session revocation service is unavailable");
        }
        userAdminService.getUser(userId);
        return success(sessionRevocationService.revokeAll(userId));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('security.role.read')")
    public ApiResponse<List<RoleResponse>> getRoles(CurrentUser currentUser) {
        return success(roleService.getRoles());
    }

    @GetMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('security.role.read')")
    public ApiResponse<RoleDetailResponse> getRole(@PathVariable UUID id, CurrentUser currentUser) {
        return success(roleService.getRole(id));
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('security.permission.read')")
    public ApiResponse<List<PermissionResponse>> getPermissions(CurrentUser currentUser) {
        return success(permissionService.listPermissions(currentUser));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('security.role.manage')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RoleResponse> createRole(
            CurrentUser currentUser, @Valid @RequestBody CreateRoleRequest request) {
        RoleResponse response = roleService.createRole(request);
        return success(response);
    }

    @PatchMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('security.role.manage')")
    public ApiResponse<RoleResponse> updateRole(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody UpdateRoleRequest request) {
        RoleResponse response = roleService.updateRole(id, request);
        return success(response);
    }

    @PostMapping("/roles/{id}/activate")
    @PreAuthorize("hasAuthority('security.role.manage')")
    public ApiResponse<RoleResponse> activateRole(@PathVariable UUID id, CurrentUser currentUser) {
        return success(roleService.activateRole(id));
    }

    @PostMapping("/roles/{id}/deactivate")
    @PreAuthorize("hasAuthority('security.role.manage')")
    public ApiResponse<RoleResponse> deactivateRole(@PathVariable UUID id, CurrentUser currentUser) {
        return success(roleService.deactivateRole(id));
    }

    @PostMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('security.role.manage')")
    public ApiResponse<RoleDetailResponse> assignRolePermission(@PathVariable UUID id,
            CurrentUser currentUser, @Valid @RequestBody AssignPermissionRequest request) {
        return success(roleService.assignPermission(id, request.permissionId()));
    }

    @DeleteMapping("/roles/{id}/permissions/{permissionId}")
    @PreAuthorize("hasAuthority('security.role.manage')")
    public ApiResponse<RoleDetailResponse> removeRolePermission(@PathVariable UUID id,
            @PathVariable UUID permissionId, CurrentUser currentUser) {
        return success(roleService.removePermission(id, permissionId));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
