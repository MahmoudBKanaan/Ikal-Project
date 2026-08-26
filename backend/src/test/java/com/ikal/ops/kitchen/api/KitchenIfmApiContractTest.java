package com.ikal.ops.kitchen.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.kitchen.dto.BrandKitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenSummary;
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
class KitchenIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmKitchenRouteSurfaceAndSharedKitchenAssignments() {
        assertThat(KitchenController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/kitchens");
        assertRoute("searchKitchens", GetMapping.class, "", "kitchen.read");
        assertRoute("getKitchen", GetMapping.class, "/{id}", "kitchen.read");
        assertRoute("createKitchen", PostMapping.class, "", "kitchen.manage");
        assertRoute("updateKitchen", PatchMapping.class, "/{id}", "kitchen.manage");
        assertRoute("assignBrandToKitchen", PostMapping.class,
                "/brand-assignments", "kitchen.manage");
        assertRoute("updateBrandKitchenAssignment", PatchMapping.class,
                "/brand-assignments/{id}", "kitchen.manage");
    }

    @Test
    void ifmKitchenProjectionContainsBilingualOperationalFields() {
        assertThat(Arrays.stream(KitchenSummary.class.getRecordComponents())
                .map(component -> component.getName()))
                .contains("id", "ikalCompanyId", "outletId", "brandId",
                        "brandNameEn", "brandNameAr", "city", "nameEn", "nameAr",
                        "kitchenType", "capacityLevel", "status");
        assertThat(Arrays.stream(BrandKitchenResponse.class.getRecordComponents())
                .map(component -> component.getName()))
                .contains("id", "brandId", "kitchenId");
    }

    @Test
    void ifmKitchenOperationsUseLayeredScopesAndSharedPagination() throws Exception {
        String service = source("kitchen/service/DefaultKitchenService.java");
        String pagination = source("common/api/ManagementListPaginationAdvice.java");

        assertThat(service)
                .contains("RequiredScope.ikalCompany", "RequiredScope.outlet", "RequiredScope.kitchen")
                .contains("permissionService.require")
                .contains("BRAND_KITCHEN");
        assertThat(pagination).contains("PaginationRequest.of", "PageResponse.of");
    }

    private static void assertRoute(String name,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(KitchenController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
        assertThat(method.isAnnotationPresent(mappingType)).as(name).isTrue();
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
