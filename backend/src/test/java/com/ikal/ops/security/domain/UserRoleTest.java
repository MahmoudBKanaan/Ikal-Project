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

class UserRoleTest {

    @Test
    void createsUserRoleAssignment() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();

        UserRole userRole = new UserRole(userId, roleId);

        assertThat(userRole.getUserId()).isEqualTo(userId);
        assertThat(userRole.getRoleId()).isEqualTo(roleId);
    }

    @Test
    void requiresUserAndRoleIds() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();

        assertThatThrownBy(() -> new UserRole(null, roleId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
        assertThatThrownBy(() -> new UserRole(userId, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("roleId is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(UserRole.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(UserRole.class.getAnnotation(Table.class).name()).isEqualTo("user_roles");

        Constructor<UserRole> constructor = UserRole.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("userId", "user_id");
        assertField("roleId", "role_id");
    }

    private static Field field(String name) throws NoSuchFieldException {
        return UserRole.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName) throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }
}
