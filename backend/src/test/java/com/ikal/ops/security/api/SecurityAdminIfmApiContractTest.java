package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.security.dto.AccessScopeResponse;
import com.ikal.ops.security.dto.PermissionResponse;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.UserResponse;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class SecurityAdminIfmApiContractTest {

    @Test
    void exposesIfmUserRolePermissionAndScopeRoutes() {
        assertThat(SecurityController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/security");
        Map<String, Route> routes = Map.ofEntries(
                Map.entry("getUsers", new Route(GetMapping.class, "/users", "security.user.read")),
                Map.entry("getUser", new Route(GetMapping.class, "/users/{id}", "security.user.read")),
                Map.entry("createUser", new Route(PostMapping.class, "/users", "security.user.manage")),
                Map.entry("activateUser", new Route(PostMapping.class, "/users/{id}/activate", "security.user.manage")),
                Map.entry("listUserSessions", new Route(GetMapping.class, "/users/{id}/sessions", "security.user.manage")),
                Map.entry("updateUser", new Route(PatchMapping.class, "/users/{userId}", "security.user.manage")),
                Map.entry("assignRole", new Route(PostMapping.class, "/users/{userId}/roles", "security.user.manage")),
                Map.entry("assignScope", new Route(PostMapping.class, "/users/{userId}/scopes", "security.scope.manage")),
                Map.entry("getRoles", new Route(GetMapping.class, "/roles", "security.role.read")),
                Map.entry("getPermissions", new Route(GetMapping.class, "/permissions", "security.permission.read")),
                Map.entry("createRole", new Route(PostMapping.class, "/roles", "security.role.manage")),
                Map.entry("updateRole", new Route(PatchMapping.class, "/roles/{id}", "security.role.manage")),
                Map.entry("activateRole", new Route(PostMapping.class, "/roles/{id}/activate", "security.role.manage")),
                Map.entry("deactivateRole", new Route(PostMapping.class, "/roles/{id}/deactivate", "security.role.manage")));
        routes.forEach((name, route) -> assertRoute(SecurityController.class, name, route));

        assertThat(AccessScopeController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/security/scopes");
        assertRoute(AccessScopeController.class, "list",
                new Route(GetMapping.class, "", "security.scope.read"));
        assertRoute(AccessScopeController.class, "getScope",
                new Route(GetMapping.class, "/{id}", "security.scope.read"));
    }

    @Test
    void ifmSecurityCatalogsExposeOperationalAndBilingualFields() {
        assertThat(componentNames(UserResponse.class)).contains("id", "ikalCompanyId", "email",
                "phone", "displayName", "userType", "status", "mfaEnabled", "identities");
        assertThat(componentNames(RoleResponse.class)).containsExactly("id", "ikalCompanyId",
                "code", "nameEn", "nameAr", "status");
        assertThat(componentNames(PermissionResponse.class)).containsExactly("id", "code", "domain",
                "resource", "action", "descriptionEn", "descriptionAr");
        assertThat(componentNames(AccessScopeResponse.class)).containsExactly("id", "ikalCompanyId",
                "scopeType", "scopeId", "nameEn", "nameAr");
        assertThat(componentNames(PageResponse.class)).contains("content", "page", "size",
                "totalElements", "totalPages", "hasNext", "hasPrevious");
    }

    @Test
    void ifmSecurityAdministrationEnforcesTenantScopeAndAuditsAssignments() throws Exception {
        String users = source("security/service/UserAdminService.java");
        String roles = source("security/service/RoleService.java");
        String permissions = source("security/PermissionService.java");
        String scopes = source("security/service/AccessScopeService.java");

        assertThat(users).contains("searchAccessible(actor.ikalCompanyId()",
                "RequiredScope.ikalCompany(actor.ikalCompanyId())", "recordRoleAssigned",
                "recordScopeAssigned", "accessibleUser(userId, actor.ikalCompanyId())");
        assertThat(roles).contains("searchAccessible(actor.ikalCompanyId()",
                "RequiredScope.ikalCompany(actor.ikalCompanyId())",
                "findAccessibleById(roleId, actor.ikalCompanyId())");
        assertThat(permissions).contains("security.permission.read",
                "RequiredScope.ikalCompany(currentUser.ikalCompanyId())");
        assertThat(scopes).contains("security.scope.read",
                "RequiredScope.ikalCompany(user.ikalCompanyId())",
                "searchAccessible(user.ikalCompanyId(), normalized)",
                "findAccessibleById(id, user.ikalCompanyId())");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertRoute(Class<?> controller, String name, Route route) {
        Method method = Arrays.stream(controller.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
        String[] paths;
        if (route.mapping() == GetMapping.class) paths = method.getAnnotation(GetMapping.class).value();
        else if (route.mapping() == PostMapping.class) paths = method.getAnnotation(PostMapping.class).value();
        else paths = method.getAnnotation(PatchMapping.class).value();
        if (route.path().isEmpty()) assertThat(paths).isEmpty();
        else assertThat(paths).containsExactly(route.path());
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('" + route.permission() + "')");
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }

    private record Route(Class<? extends java.lang.annotation.Annotation> mapping,
            String path, String permission) { }
}
