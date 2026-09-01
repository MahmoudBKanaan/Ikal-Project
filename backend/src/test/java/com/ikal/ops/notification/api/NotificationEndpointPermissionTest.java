package com.ikal.ops.notification.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.api.CustomerNotificationController;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Least-privilege contracts for SKB notification APIs and permission seeds. */
@Tag("unit")
class NotificationEndpointPermissionTest {

    @Test
    void everyTemplateManagementHandlerDeclaresExactReadOrManageAuthority() {
        Map<String, String> expected = Map.of(
                "searchNotificationTemplates", "hasAuthority('notification.template.manage')",
                "createNotificationTemplate", "hasAuthority('notification.template.manage')",
                "getNotificationTemplate", "hasAuthority('notification.template.manage')",
                "updateNotificationTemplate", "hasAuthority('notification.template.manage')",
                "previewNotificationTemplate", "hasAuthority('notification.template.manage')",
                "sendNotification", "hasAuthority('notification.send')",
                "searchNotifications", "hasAnyAuthority('notification.template.manage','notification.send')",
                "getNotificationDeliveries", "hasAnyAuthority('notification.template.manage','notification.send')",
                "retryNotificationDelivery", "hasAuthority('notification.send')");

        assertThat(NotificationTemplateManagementController.class.getDeclaredMethods())
                .filteredOn(NotificationEndpointPermissionTest::isRequestHandler)
                .hasSize(expected.size())
                .allSatisfy(method -> {
                    assertThat(expected).containsKey(method.getName());
                    assertPermission(method, expected.get(method.getName()));
                });
    }

    @Test
    void customerListRequiresAuthenticationAndCannotAcceptRecipientOverride() throws Exception {
        Method list = CustomerNotificationController.class.getDeclaredMethod(
                "list", CurrentUser.class, Integer.class, Integer.class);

        assertPermission(list, "isAuthenticated()");
        assertThat(list.getParameters())
                .extracting(Parameter::getType)
                .containsExactly(CurrentUser.class, Integer.class, Integer.class)
                .doesNotContain(UUID.class);
        assertThat(list.getParameters())
                .filteredOn(parameter -> parameter.isAnnotationPresent(RequestParam.class))
                .extracting(Parameter::getName)
                .doesNotContain("recipientUserId", "userId", "customerId");
    }

    @Test
    void activeMvpPermissionSeedKeepsNotificationReadAndManageSeparate() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V42__seed_security_active_mvp_permissions.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("('notification.read', 'notification', 'notification', 'read'")
                .contains("('notification.manage', 'notification', 'notification', 'manage'");
        assertThat(migration.indexOf("'notification.read'"))
                .isNotEqualTo(migration.indexOf("'notification.manage'"));
    }

    private static void assertPermission(Method method, String expectedExpression) {
        PreAuthorize annotation = method.getAnnotation(PreAuthorize.class);
        assertThat(annotation)
                .as("%s must declare @PreAuthorize", method.getName())
                .isNotNull();
        assertThat(annotation.value()).isEqualTo(expectedExpression);
    }

    private static boolean isRequestHandler(Method method) {
        return method.isAnnotationPresent(GetMapping.class)
                || method.isAnnotationPresent(PostMapping.class)
                || method.isAnnotationPresent(PatchMapping.class);
    }
}
