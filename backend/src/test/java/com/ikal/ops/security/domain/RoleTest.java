package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RoleTest {

    @Test
    void createsActiveCompanyScopedRole() {
        UUID companyId = UUID.randomUUID();

        Role role = new Role(companyId, " security.admin ", " Security Admin ", "Security Admin AR");

        assertThat(role.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(role.getCode()).isEqualTo("security.admin");
        assertThat(role.getNameEn()).isEqualTo("Security Admin");
        assertThat(role.getNameAr()).isEqualTo("Security Admin AR");
        assertThat(role.getStatus()).isEqualTo(RoleStatus.ACTIVE);
    }

    @Test
    void requiresCodeAndEnglishName() {
        UUID companyId = UUID.randomUUID();

        assertThatThrownBy(() -> new Role(companyId, " ", "Security Admin", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> new Role(companyId, "security.admin", " ", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
    }

    @Test
    void supportsKnowledgeBaseLifecycleMethods() {
        Role role = new Role(UUID.randomUUID(), "security.admin", "Security Admin", null);

        role.deactivate("not used");
        role.rename("Security Manager", "Security Manager AR");

        assertThat(role.getStatus()).isEqualTo(RoleStatus.INACTIVE);
        assertThat(role.getNameEn()).isEqualTo("Security Manager");
        assertThat(role.getNameAr()).isEqualTo("Security Manager AR");

        role.activate();
        role.rename("Security Manager", " ");

        assertThat(role.getStatus()).isEqualTo(RoleStatus.ACTIVE);
        assertThat(role.getNameAr()).isNull();
    }

    @Test
    void requiresDeactivationReasonAndRenamedEnglishName() {
        Role role = new Role(UUID.randomUUID(), "security.admin", "Security Admin", null);

        assertThatThrownBy(() -> role.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> role.rename(" ", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(Role.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Role.class.getAnnotation(Table.class).name()).isEqualTo("roles");

        Constructor<Role> constructor = Role.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("code", "code", false);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", true);
        assertField("status", "status", false);

        Enumerated enumerated = field("status").getAnnotation(Enumerated.class);
        assertThat(enumerated).isNotNull();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Role.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
