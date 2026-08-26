package com.ikal.ops.hr.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.dto.UpdateEmployeeRequest;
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
class EmployeeIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmEmployeeRouteSurface() {
        assertBasePath(EmployeeManagementController.class);
        assertBasePath(EmployeeCreationController.class);
        assertBasePath(EmployeeDetailController.class);
        assertBasePath(EmployeeUpdateController.class);

        assertRoute(EmployeeManagementController.class, "searchEmployees", GetMapping.class,
                "", "hr.employee.read");
        assertRoute(EmployeeCreationController.class, "createEmployee", PostMapping.class,
                "", "hr.employee.manage");
        assertRoute(EmployeeDetailController.class, "getEmployee", GetMapping.class,
                "/{id}", "hr.employee.sensitive.read");
        assertRoute(EmployeeUpdateController.class, "updateEmployee", PatchMapping.class,
                "/{id}", "hr.employee.sensitive.update");
    }

    @Test
    void ifmEmployeeContractsSeparateSearchDataFromSensitiveDetail() {
        assertThat(componentNames(EmployeeSummary.class))
                .containsExactly("id", "legalEntityId", "departmentId", "brandId", "outletId",
                        "employeeNumber", "fullNameEn", "fullNameAr", "hireDate", "status",
                        "documentExpiryIndicator", "nearestDocumentExpiryDate")
                .doesNotContain("phone", "email");
        assertThat(componentNames(EmployeeResponse.class))
                .containsExactly("id", "legalEntityId", "brandId", "employeeNumber",
                        "fullNameEn", "fullNameAr", "phone", "email", "hireDate", "status");
        assertThat(componentNames(CreateEmployeeRequest.class))
                .containsExactly("legalEntityId", "brandId", "employeeNumber", "fullNameEn",
                        "fullNameAr", "phone", "email", "hireDate");
        assertThat(componentNames(UpdateEmployeeRequest.class))
                .containsExactly("legalEntityId", "brandId", "fullNameEn", "fullNameAr",
                        "phone", "email", "hireDate");
        assertThat(componentNames(PageResponse.class))
                .contains("content", "page", "size", "totalElements", "totalPages",
                        "hasNext", "hasPrevious");
    }

    @Test
    void ifmEmployeeOperationsEnforceScopeMaskingAuditAndTypedFilters() throws Exception {
        String searchController = source("hr/api/EmployeeManagementController.java");
        String search = source("hr/service/EmployeeSearchService.java");
        String create = source("hr/service/EmployeeCreationService.java");
        String detail = source("hr/service/EmployeeDetailService.java");
        String update = source("hr/service/EmployeeUpdateService.java");
        String response = source("hr/dto/EmployeeResponse.java");
        String createRequest = source("hr/dto/CreateEmployeeRequest.java");
        String updateRequest = source("hr/dto/UpdateEmployeeRequest.java");

        assertThat(searchController).contains("UUID legalEntityId", "UUID departmentId",
                "UUID brandId", "UUID outletId", "EmployeeStatus status",
                "EmployeeDocumentExpiryIndicator documentExpiry", "Integer page", "Integer size",
                "name = \"q\"");
        assertThat(search).contains("RequiredScope.ikalCompany(user.ikalCompanyId())",
                "ArabicSearchNormalizer.normalizeForSearch",
                "ScopeType.LEGAL_ENTITY", "ScopeType.BRAND", "ScopeType.OUTLET",
                "ScopeType.DEPARTMENT", "pagination.toPageable(stableSort)");
        assertThat(create).contains("RequiredScope.ikalCompany(companyId)",
                "validateLegalEntity", "validateBrand",
                "new Employee(companyId, command.legalEntityId()");
        assertThat(detail).contains("findByIdAndIkalCompanyIdAndDeletedAtIsNull",
                "RequiredScope.legalEntity", "RequiredScope.brand",
                "recordEmployeeSensitiveDataRead");
        assertThat(update).contains("hr.employee.sensitive.update",
                "RequiredScope.legalEntity", "RequiredScope.brand",
                "recordEmployeeSensitiveDataUpdated");
        assertThat(response).contains("maskedSensitiveFields", "maskPhone", "maskEmail",
                "fullNameEn=[REDACTED]", "fullNameAr=[REDACTED]");
        assertThat(createRequest).doesNotContain("ikalCompanyId", "EmployeeStatus status");
        assertThat(updateRequest).doesNotContain("ikalCompanyId", "employeeNumber",
                "EmployeeStatus status");
    }

    private static void assertBasePath(Class<?> controller) {
        assertThat(controller.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/hr/employees");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertRoute(Class<?> controller, String methodName,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(controller.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst().orElseThrow();
        String[] paths;
        if (mappingType == GetMapping.class) {
            paths = method.getAnnotation(GetMapping.class).value();
        } else if (mappingType == PostMapping.class) {
            paths = method.getAnnotation(PostMapping.class).value();
        } else {
            paths = method.getAnnotation(PatchMapping.class).value();
        }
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
