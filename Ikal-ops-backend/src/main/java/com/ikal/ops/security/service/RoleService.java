package com.ikal.ops.security.service;

import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.RoleResponse;
import java.util.List;

public interface RoleService {

    List<RoleResponse> getRoles();

    RoleResponse createRole(CreateRoleRequest request);
}
