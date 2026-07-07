package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "role_permissions")
public class RolePermission extends BaseEntity {

    @Column(name = "role_id", nullable = false, updatable = false)
    private UUID roleId;

    @Column(name = "permission_id", nullable = false, updatable = false)
    private UUID permissionId;

    protected RolePermission() {
    }

    public RolePermission(UUID roleId, UUID permissionId) {
        this.roleId = Objects.requireNonNull(roleId, "roleId is required");
        this.permissionId = Objects.requireNonNull(permissionId, "permissionId is required");
    }

    public UUID getRoleId() {
        return roleId;
    }

    public UUID getPermissionId() {
        return permissionId;
    }
}
