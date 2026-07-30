package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RolePermissionTest {

    @Test
    void createsRolePermissionAssignment() {
        UUID roleId = UUID.randomUUID();
        UUID permissionId = UUID.randomUUID();

        RolePermission rolePermission = new RolePermission(roleId, permissionId);

        assertThat(rolePermission.getRoleId()).isEqualTo(roleId);
        assertThat(rolePermission.getPermissionId()).isEqualTo(permissionId);
    }

    @Test
    void requiresRoleAndPermissionIds() {
        UUID roleId = UUID.randomUUID();
        UUID permissionId = UUID.randomUUID();

        assertThatThrownBy(() -> new RolePermission(null, permissionId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("roleId is required");
        assertThatThrownBy(() -> new RolePermission(roleId, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("permissionId is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(RolePermission.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(RolePermission.class.getAnnotation(Table.class).name()).isEqualTo("role_permissions");

        Constructor<RolePermission> constructor = RolePermission.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("roleId", "role_id");
        assertField("permissionId", "permission_id");
    }

    private static Field field(String name) throws NoSuchFieldException {
        return RolePermission.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName) throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }
}
