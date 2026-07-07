package com.ikal.ops.security.api;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.dto.UserResponse;
import com.ikal.ops.security.service.RoleService;
import com.ikal.ops.security.service.UserAdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/security")
public class SecurityController {

    private final UserAdminService userAdminService;
    private final RoleService roleService;
    private final AuditService auditService;

    public SecurityController(UserAdminService userAdminService, RoleService roleService, AuditService auditService) {
        this.userAdminService = userAdminService;
        this.roleService = roleService;
        this.auditService = auditService;
    }

    @GetMapping("/users")
    public ApiResponse<List<UserResponse>> getUsers() {
        return success(userAdminService.getUsers());
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userAdminService.createUser(request);
        auditService.recordSensitiveWrite("security_user", response.id());
        return success(response);
    }

    @PatchMapping("/users/{userId}")
    public ApiResponse<UserResponse> updateUser(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRequest request) {
        UserResponse response = userAdminService.updateUser(userId, request);
        auditService.recordSensitiveWrite("security_user", userId);
        return success(response);
    }

    @PostMapping("/users/{userId}/roles")
    public ApiResponse<UserResponse> assignRole(
            @PathVariable UUID userId,
            @Valid @RequestBody AssignRoleRequest request) {
        UserResponse response = userAdminService.assignRole(userId, request);
        auditService.recordRoleChange(userId, request.roleId(), "user.role.assigned");
        return success(response);
    }

    @PostMapping("/users/{userId}/scopes")
    public ApiResponse<UserResponse> assignScope(
            @PathVariable UUID userId,
            @Valid @RequestBody AssignScopeRequest request) {
        UserResponse response = userAdminService.assignScope(userId, request);
        auditService.recordScopeChange(userId, request.accessScopeId(), "user.scope.assigned");
        return success(response);
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleResponse>> getRoles() {
        return success(roleService.getRoles());
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RoleResponse> createRole(@Valid @RequestBody CreateRoleRequest request) {
        RoleResponse response = roleService.createRole(request);
        auditService.recordRoleChange(null, response.id(), "role.created");
        return success(response);
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
