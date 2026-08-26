package com.ikal.ops.menu.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.service.DefaultOrderPricingEngine;
import io.swagger.v3.oas.annotations.Operation;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class ModifierSpecificationIfmContractTest {

    @Test
    void exposesCanonicalModifierAndSpecificationManagementSurface() {
        assertThat(SpecificationGroupManagementController.class
                .getAnnotation(RequestMapping.class).value()).containsExactly("/api/v1/menu");

        assertRoute("search", GetMapping.class, "/specification-groups", "searchSpecificationGroups");
        assertRoute("detail", GetMapping.class, "/specification-groups/{id}", "getSpecificationGroup");
        assertRoute("create", PostMapping.class, "/specification-groups", "createSpecificationGroup");
        assertRoute("update", PatchMapping.class, "/specification-groups/{id}", "updateSpecificationGroup");
        assertRoute("transition", PostMapping.class,
                "/specification-groups/{id}/{action:activate|deactivate}", "transitionSpecificationGroup");
        assertRoute("listOptions", GetMapping.class,
                "/specification-groups/{id}/options", "listSpecificationGroupOptions");
        assertRoute("createOption", PostMapping.class,
                "/specification-groups/{id}/options", "createSpecificationGroupOption");
        assertRoute("updateOption", PatchMapping.class,
                "/specification-group-options/{id}", "updateSpecificationGroupOption");
        assertRoute("transitionOption", PostMapping.class,
                "/specification-group-options/{id}/{action:activate|deactivate}",
                "transitionSpecificationGroupOption");
        assertRoute("reorderOptions", PostMapping.class,
                "/specification-groups/{id}/options/reorder", "reorderSpecificationGroupOptions");
        assertRoute("assignments", GetMapping.class,
                "/items/{itemId}/specification-groups", "listItemSpecificationGroupAssignments");
        assertRoute("assign", PostMapping.class,
                "/items/{itemId}/specification-groups/{groupId}", "assignSpecificationGroupToItem");
        assertRoute("unassign", DeleteMapping.class,
                "/items/{itemId}/specification-groups/{groupId}", "unassignSpecificationGroupFromItem");
    }

    @Test
    void mutationsUseCanonicalPermissionAndPricingUsesSharedSavedRuleValidators() {
        Arrays.stream(SpecificationGroupManagementController.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(PostMapping.class)
                        || method.isAnnotationPresent(PatchMapping.class)
                        || method.isAnnotationPresent(DeleteMapping.class))
                .forEach(method -> assertThat(method.getAnnotation(PreAuthorize.class).value())
                        .contains("menu.modifier.manage"));

        assertThat(Arrays.stream(DefaultOrderPricingEngine.class.getDeclaredFields())
                .map(field -> field.getType().getSimpleName()))
                .contains("OrderModifierSelectionValidator", "OrderItemSpecificationValidator");
    }

    private static void assertRoute(String name,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String operationId) {
        Method method = Arrays.stream(SpecificationGroupManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
        String[] paths;
        if (mappingType == GetMapping.class) paths = method.getAnnotation(GetMapping.class).value();
        else if (mappingType == PostMapping.class) paths = method.getAnnotation(PostMapping.class).value();
        else if (mappingType == PatchMapping.class) paths = method.getAnnotation(PatchMapping.class).value();
        else paths = method.getAnnotation(DeleteMapping.class).value();
        assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(Operation.class).operationId()).isEqualTo(operationId);
    }
}
