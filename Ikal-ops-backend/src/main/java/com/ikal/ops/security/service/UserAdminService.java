package com.ikal.ops.security.service;

import com.ikal.ops.security.dto.AssignRoleRequest;
import com.ikal.ops.security.dto.AssignScopeRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
import com.ikal.ops.security.dto.UpdateUserRequest;
import com.ikal.ops.security.dto.UserResponse;
import java.util.List;
import java.util.UUID;

public interface UserAdminService {

    List<UserResponse> getUsers();

    UserResponse createUser(CreateUserRequest request);

    UserResponse updateUser(UUID userId, UpdateUserRequest request);

    UserResponse assignRole(UUID userId, AssignRoleRequest request);

    UserResponse assignScope(UUID userId, AssignScopeRequest request);
}
