package com.ikal.ops.legalentity.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.legalentity.dto.LegalEntityResponse;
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
class LegalEntityIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmLegalEntityRouteSurface() {
        assertThat(LegalEntityController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/legal-entities");
        assertRoute("searchLegalEntities", GetMapping.class, "", "legal_entity.read");
        assertRoute("getLegalEntity", GetMapping.class, "/{id}", "legal_entity.read");
        assertRoute("createLegalEntity", PostMapping.class, "", "legal_entity.manage");
        assertRoute("updateLegalEntity", PatchMapping.class, "/{id}", "legal_entity.manage");
    }

    @Test
    void ifmProjectionIsBilingualAndDoesNotExposeCertificateMaterial() {
        assertThat(Arrays.stream(LegalEntityResponse.class.getRecordComponents())
                .map(component -> component.getName()))
                .contains("id", "ikalCompanyId", "brandId", "legalNameEn", "legalNameAr",
                        "commercialRegistrationNumber", "vatRegistrationNumber",
                        "nationalAddress", "city", "countryCode", "status")
                .doesNotContain("certificate", "certificateContent", "privateKey", "secret");
    }

    @Test
    void ifmOperationsUseScopedPermissionsAndSharedPagination() throws Exception {
        String service = source("legalentity/service/DefaultLegalEntityService.java");
        String pagination = source("common/api/ManagementListPaginationAdvice.java");

        assertThat(service)
                .contains("RequiredScope.ikalCompany", "RequiredScope.legalEntity")
                .contains("permissionService.require");
        assertThat(service).contains("legal_entity.certificate.manage");
        assertThat(pagination).contains("PaginationRequest.of", "PageResponse.of");
    }

    private static void assertRoute(String name,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(LegalEntityController.class.getDeclaredMethods())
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
