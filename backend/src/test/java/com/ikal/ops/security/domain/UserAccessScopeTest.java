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

class UserAccessScopeTest {

    @Test
    void createsUserAccessScopeAssignment() {
        UUID userId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();

        UserAccessScope userAccessScope = new UserAccessScope(userId, accessScopeId);

        assertThat(userAccessScope.getUserId()).isEqualTo(userId);
        assertThat(userAccessScope.getAccessScopeId()).isEqualTo(accessScopeId);
    }

    @Test
    void requiresUserAndAccessScopeIds() {
        UUID userId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();

        assertThatThrownBy(() -> new UserAccessScope(null, accessScopeId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
        assertThatThrownBy(() -> new UserAccessScope(userId, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("accessScopeId is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(UserAccessScope.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(UserAccessScope.class.getAnnotation(Table.class).name()).isEqualTo("user_access_scopes");

        Constructor<UserAccessScope> constructor = UserAccessScope.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("userId", "user_id");
        assertField("accessScopeId", "access_scope_id");
    }

    private static Field field(String name) throws NoSuchFieldException {
        return UserAccessScope.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName) throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }
}
