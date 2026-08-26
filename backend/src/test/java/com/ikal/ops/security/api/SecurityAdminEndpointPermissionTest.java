package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;

/** Guards the least-privilege contract for every security administration handler. */
class SecurityAdminEndpointPermissionTest {

    @Test
    void everySecurityControllerEndpointDeclaresItsRequiredPermission() throws Exception {
        Map<String, String> expected = Map.ofEntries(
                Map.entry("getUsers", "hasAuthority('security.user.read')"),
                Map.entry("getUser", "hasAuthority('security.user.read')"),
                Map.entry("createUser", "hasAuthority('security.user.manage')"),
                Map.entry("createInternalUser", "hasAuthority('security.user.manage')"),
                Map.entry("updateUser", "hasAuthority('security.user.manage')"),
                Map.entry("activateUser", "hasAuthority('security.user.manage')"),
                Map.entry("listUserSessions", "hasAuthority('security.user.manage')"),
                Map.entry("assignRole", "hasAuthority('security.user.manage')"),
                Map.entry("assignScope", "hasAuthority('security.scope.manage')"),
                Map.entry("getRoles", "hasAuthority('security.role.read')"),
                Map.entry("getRole", "hasAuthority('security.role.read')"),
                Map.entry("getPermissions", "hasAuthority('security.permission.read')"),
                Map.entry("createRole", "hasAuthority('security.role.manage')"),
                Map.entry("updateRole", "hasAuthority('security.role.manage')"),
                Map.entry("activateRole", "hasAuthority('security.role.manage')"),
                Map.entry("deactivateRole", "hasAuthority('security.role.manage')"),
                Map.entry("assignRolePermission", "hasAuthority('security.role.manage')"),
                Map.entry("effectiveAccess", "hasAuthority('security.user.read')"),
                Map.entry("revokeSessions", "hasAuthority('security.user.manage')"));

        assertThat(SecurityController.class.getDeclaredMethods())
                .filteredOn(SecurityAdminEndpointPermissionTest::isRequestHandler)
                .hasSize(expected.size())
                .allSatisfy(method -> {
                    assertThat(expected).containsKey(method.getName());
                    assertPermission(method, expected.get(method.getName()));
                });
    }

    @Test
    void accountDisableEndpointRequiresUserManagementPermission() throws Exception {
        Method method = AccountStatusController.class.getDeclaredMethod(
                "disable", java.util.UUID.class, com.ikal.ops.security.CurrentUser.class, DisableUserRequest.class);

        assertPermission(method, "hasAuthority('security.user.manage')");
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
