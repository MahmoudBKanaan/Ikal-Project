package com.ikal.ops.outlet.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSummary;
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
class OutletIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmOutletRouteSurface() {
        assertThat(OutletController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/outlets");
        assertRoute("searchOutlets", GetMapping.class, "", "outlet.read");
        assertRoute("getOutlet", GetMapping.class, "/{id}", "outlet.read");
        assertRoute("createOutlet", PostMapping.class, "", "outlet.manage");
        assertRoute("updateOutlet", PatchMapping.class, "/{id}", "outlet.manage");
    }

    @Test
    void ifmOutletProjectionContainsBilingualLocationAndLifecycleFields() {
        assertThat(Arrays.stream(OutletSummary.class.getRecordComponents())
                .map(component -> component.getName()))
                .contains("id", "ikalCompanyId", "legalEntityId", "brandId",
                        "brandNameEn", "brandNameAr", "nameEn", "nameAr",
                        "outletType", "city", "status", "weeklyHours");
    }

    @Test
    void ifmOutletOperationsUseLayeredScopeChecksAndSharedPagination() throws Exception {
        String service = source("outlet/service/DefaultOutletService.java");
        String pagination = source("common/api/ManagementListPaginationAdvice.java");

        assertThat(service)
                .contains("RequiredScope.ikalCompany", "RequiredScope.brand", "RequiredScope.outlet")
                .contains("permissionService.require");
        assertThat(pagination).contains("PaginationRequest.of", "PageResponse.of");
    }

    private static void assertRoute(String name,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(OutletController.class.getDeclaredMethods())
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
