package com.ikal.ops.brand.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.dto.BrandResponse;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class BrandIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmBrandRouteSurface() {
        RequestMapping base = BrandController.class.getAnnotation(RequestMapping.class);
        assertThat(base.value()).containsExactly("/api/v1/brands");

        assertRoute("searchBrands", GetMapping.class, "", "brand.read");
        assertRoute("getBrand", GetMapping.class, "/{id}", "brand.read");
        assertRoute("createBrand", PostMapping.class, "", "brand.manage");
        assertRoute("updateBrand", PatchMapping.class, "/{id}", "brand.manage");
        assertRoute("activateBrand", PostMapping.class, "/{id}/activate", "brand.manage");
        assertRoute("deactivateBrand", PostMapping.class, "/{id}/deactivate", "brand.manage");
    }

    @Test
    void ifmBrandProjectionContainsBilingualLifecycleAndOwnershipFields() {
        assertThat(Arrays.stream(BrandResponse.class.getRecordComponents())
                .map(component -> component.getName()))
                .contains("id", "ikalCompanyId", "legalEntityId", "brandCode",
                        "nameEn", "nameAr", "descriptionEn", "descriptionAr",
                        "brandType", "positioning", "status");
    }

    @Test
    void ifmCollectionUsesSharedManagementPaginationBoundary() throws Exception {
        String advice = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src", "main", "java", "com", "ikal", "ops", "common", "api",
                "ManagementListPaginationAdvice.java"));
        assertThat(advice)
                .contains("PaginationRequest.of", "PageResponse.of")
                .contains("isManagementPath");
    }

    private static void assertRoute(String methodName,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(BrandController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst().orElseThrow();
        assertThat(method.isAnnotationPresent(mappingType)).as(methodName).isTrue();
        String[] paths;
        if (mappingType == GetMapping.class) paths = method.getAnnotation(GetMapping.class).value();
        else if (mappingType == PostMapping.class) paths = method.getAnnotation(PostMapping.class).value();
        else paths = method.getAnnotation(PatchMapping.class).value();
        if (path.isEmpty()) assertThat(paths).isEmpty();
        else assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('" + permission + "')");
    }
}
