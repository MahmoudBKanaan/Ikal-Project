package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

class PermissionTest {

    @Test
    void createsPermissionFromKnowledgeBaseParts() {
        Permission permission = new Permission(
                " orders.order.read ",
                " orders ",
                " order ",
                " read ");

        assertThat(permission.getCode()).isEqualTo("orders.order.read");
        assertThat(permission.getDomain()).isEqualTo("orders");
        assertThat(permission.getResource()).isEqualTo("order");
        assertThat(permission.getAction()).isEqualTo("read");
    }

    @Test
    void requiresPermissionIdentityFields() {
        assertThatThrownBy(() -> new Permission(" ", "orders", "order", "read"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> new Permission("orders.order.read", " ", "order", "read"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("domain is required");
        assertThatThrownBy(() -> new Permission("orders.order.read", "orders", " ", "read"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("resource is required");
        assertThatThrownBy(() -> new Permission("orders.order.read", "orders", "order", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("action is required");
    }

    @Test
    void renamesDescriptionsAndTreatsBlankDescriptionsAsAbsent() {
        Permission permission = new Permission("orders.order.read", "orders", "order", "read");

        permission.renameDescription(" Read orders ", " Read orders AR ");

        assertThat(permission.getDescriptionEn()).isEqualTo("Read orders");
        assertThat(permission.getDescriptionAr()).isEqualTo("Read orders AR");

        permission.renameDescription(" ", null);

        assertThat(permission.getDescriptionEn()).isNull();
        assertThat(permission.getDescriptionAr()).isNull();
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(Permission.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Permission.class.getAnnotation(Table.class).name()).isEqualTo("permissions");

        Constructor<Permission> constructor = Permission.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("code", "code", false);
        assertField("domain", "domain", false);
        assertField("resource", "resource", false);
        assertField("action", "action", false);
        assertField("descriptionEn", "description_en", true);
        assertField("descriptionAr", "description_ar", true);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Permission.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
