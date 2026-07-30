package com.ikal.ops.menu.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.menu.dto.MenuResponse;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class MenuIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmMenuAndMenuItemRouteSurface() {
        assertBase(MenuManagementController.class, "/api/v1/menu");
        assertBase(MenuItemAdminController.class, "/api/v1/menu/items");
        assertBase(MenuItemPricingController.class, "/api/v1/menu/items");
        assertBase(MenuItemAvailabilityController.class, "/api/v1/menu/items");

        assertRoute(MenuManagementController.class, "searchMenus", GetMapping.class, "", "menu.read");
        assertRoute(MenuManagementController.class, "createMenu", PostMapping.class, "", "menu.manage");
        assertRoute(MenuManagementController.class, "getMenu", GetMapping.class, "/{id}", "menu.read");
        assertRoute(MenuManagementController.class, "updateMenu", PatchMapping.class, "/{id}", "menu.manage");
        assertRoute(MenuManagementController.class, "searchItems", GetMapping.class, "/items", "menu.read");
        assertRoute(MenuManagementController.class, "createItem", PostMapping.class, "/items", "menu.manage");
        assertRoute(MenuManagementController.class, "getItem", GetMapping.class, "/items/{id}", "menu.read");
        assertRoute(MenuManagementController.class, "updateItem", PatchMapping.class, "/items/{id}", "menu.manage");
        assertRoute(MenuManagementController.class, "activateItem", PostMapping.class, "/items/{id}/activate", "menu.manage");
        assertRoute(MenuItemAdminController.class, "markInactive", PostMapping.class, "/{id}/deactivate", "menu.manage");
        assertRoute(MenuItemPricingController.class, "createPrice", PostMapping.class, "/{id}/prices", "menu.manage");
        assertRoute(MenuItemAvailabilityController.class, "setAvailability", PostMapping.class, "/{id}/availability", "menu.manage");
    }

    @Test
    void ifmMenuProjectionsContainBilingualOperationalFields() {
        assertThat(componentNames(MenuResponse.class)).contains("id", "brandId", "nameEn", "nameAr", "status");
        assertThat(componentNames(MenuItemResponse.class))
                .contains("id", "brandId", "menuId", "menuCategoryId",
                        "displayNameEn", "displayNameAr", "descriptionEn", "descriptionAr",
                        "status");
    }

    @Test
    void ifmMenuOperationsUseBrandScopeAndSafeListControls() throws Exception {
        String menuService = source("menu/service/DefaultMenuManagementService.java");
        String itemService = source("menu/service/DefaultMenuItemManagementService.java");
        String listBoundary = source("common/api/ManagementListPaginationAdvice.java");

        assertThat(menuService).contains("RequiredScope.brand", "permissionService.require");
        assertThat(itemService).contains("RequiredScope.brand", "permissions.require");
        assertThat(listBoundary).contains("PaginationRequest.of", "SAFE_SORTS", "SAFE_FILTERS");
    }

    private static void assertBase(Class<?> controller, String path) {
        assertThat(controller.getAnnotation(RequestMapping.class).value()).containsExactly(path);
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertRoute(Class<?> controller, String name,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(controller.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
        String[] paths;
        if (mappingType == GetMapping.class) paths = method.getAnnotation(GetMapping.class).value();
        else if (mappingType == PostMapping.class) paths = method.getAnnotation(PostMapping.class).value();
        else paths = method.getAnnotation(PatchMapping.class).value();
        if (path.isEmpty()) assertThat(paths).isEmpty();
        else assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('" + permission + "')");
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
