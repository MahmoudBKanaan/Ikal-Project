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
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AppUserTest {

    @Test
    void createsActiveUserForIdentityProviderSubject() {
        UUID companyId = UUID.randomUUID();

        AppUser user = new AppUser(companyId, " user@example.com ", " Test User ");

        assertThat(user.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(user.getEmail()).isEqualTo("user@example.com");
        assertThat(user.getDisplayName()).isEqualTo("Test User");
        assertThat(user.getUserType()).isEqualTo(UserType.INTERNAL);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isMfaEnabled()).isFalse();
    }

    @Test
    void createsUserWithExplicitSkbUserType() {
        AppUser user = new AppUser(
                UUID.randomUUID(), "customer@example.com", "Customer", UserType.CUSTOMER);

        assertThat(user.getUserType()).isEqualTo(UserType.CUSTOMER);
        assertThatThrownBy(() -> new AppUser(
                        UUID.randomUUID(), "user@example.com", "User", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userType is required");
    }

    @Test
    void requiresMandatoryIdentityFields() {
        UUID companyId = UUID.randomUUID();

        assertThatThrownBy(() -> new AppUser(companyId, " ", "Test User"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email is required");
        assertThatThrownBy(() -> new AppUser(companyId, "user@example.com", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("displayName is required");
    }

    @Test
    void supportsKnowledgeBaseLifecycleMethods() {
        AppUser user = new AppUser(UUID.randomUUID(), "user@example.com", "Test User");
        Instant loginAt = Instant.parse("2026-06-29T12:00:00Z");

        user.disable("left company");
        user.enableMfa();
        user.recordLogin(loginAt);
        user.changeDisplayName("Updated User");
        user.changePhone(" +966500000000 ");

        assertThat(user.getStatus()).isEqualTo(UserStatus.DISABLED);
        assertThat(user.isMfaEnabled()).isTrue();
        assertThat(user.getLastLoginAt()).isEqualTo(loginAt);
        assertThat(user.getDisplayName()).isEqualTo("Updated User");
        assertThat(user.getPhone()).isEqualTo("+966500000000");

        user.activate();
        user.disableMfa();
        user.changePhone(" ");

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isMfaEnabled()).isFalse();
        assertThat(user.getPhone()).isNull();
    }

    @Test
    void requiresDisableReasonAndLoginTimestamp() {
        AppUser user = new AppUser(UUID.randomUUID(), "user@example.com", "Test User");

        assertThatThrownBy(() -> user.disable(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> user.recordLogin(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("loginAt is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(AppUser.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(AppUser.class.getAnnotation(Table.class).name()).isEqualTo("app_users");

        Constructor<AppUser> constructor = AppUser.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("email", "email", false);
        assertField("phone", "phone", true);
        assertField("displayName", "display_name", false);
        assertField("userType", "user_type", false);
        assertField("status", "status", false);
        assertField("mfaEnabled", "mfa_enabled", false);
        assertField("lastLoginAt", "last_login_at", true);

        Enumerated enumerated = field("status").getAnnotation(Enumerated.class);
        assertThat(enumerated).isNotNull();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);

        Enumerated userTypeEnumerated = field("userType").getAnnotation(Enumerated.class);
        assertThat(userTypeEnumerated).isNotNull();
        assertThat(userTypeEnumerated.value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return AppUser.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
