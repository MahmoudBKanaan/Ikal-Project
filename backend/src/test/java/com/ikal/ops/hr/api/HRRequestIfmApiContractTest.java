package com.ikal.ops.hr.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.hr.dto.HRRequestResponse;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class HRRequestIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmHrRequestRouteSurface() {
        assertBasePath(HRRequestManagementController.class);
        assertBasePath(HRRequestApprovalController.class);
        assertBasePath(HRRequestRejectionController.class);

        assertRoute(HRRequestManagementController.class, "searchHRRequests", GetMapping.class,
                "", "hr.request.read");
        assertRoute(HRRequestApprovalController.class, "approveHRRequest", PostMapping.class,
                "/{id}/approve", "hr.request.manage");
        assertRoute(HRRequestRejectionController.class, "rejectHRRequest", PostMapping.class,
                "/{id}/reject", "hr.request.manage");
    }

    @Test
    void ifmHrRequestProjectionContainsWorkflowAndReviewerFields() {
        assertThat(componentNames(HRRequestResponse.class))
                .containsExactly("id", "employeeId", "type", "title", "description",
                        "status", "reviewedBy", "createdAt", "reviewedAt");
        assertThat(componentNames(PageResponse.class))
                .contains("content", "page", "size", "totalElements", "totalPages",
                        "hasNext", "hasPrevious");
    }

    @Test
    void ifmHrRequestOperationsEnforceScopeWorkflowAuditAndTypedFilters() throws Exception {
        String listController = source("hr/api/HRRequestManagementController.java");
        String listing = source("hr/service/HRRequestListingService.java");
        String approval = source("hr/service/HRRequestApprovalService.java");
        String rejection = source("hr/service/HRRequestRejectionService.java");
        String request = source("hr/domain/HRRequest.java");
        String response = source("hr/dto/HRRequestResponse.java");

        assertThat(listController).contains("UUID employeeId", "HRRequestStatus status");
        assertThat(listing).contains("RequiredScope.ikalCompany(user.ikalCompanyId())",
                "searchAccessible(user.ikalCompanyId(), employeeId, status)");
        assertThat(approval).contains("RequiredScope.ikalCompany(user.ikalCompanyId())",
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", "request.approve(user.userId()",
                "audit.record");
        assertThat(rejection).contains("RequiredScope.ikalCompany(user.ikalCompanyId())",
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", "request.reject(user.userId()",
                "audit.record");
        assertThat(request).contains("only a pending HR request can be reviewed",
                "reviewedBy = Objects.requireNonNull", "reviewedAt = Objects.requireNonNull");
        assertThat(response).contains("title=[REDACTED]", "description=[REDACTED]");
    }

    private static void assertBasePath(Class<?> controller) {
        assertThat(controller.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/hr/requests");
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
        String[] paths = mappingType == GetMapping.class
                ? method.getAnnotation(GetMapping.class).value()
                : method.getAnnotation(PostMapping.class).value();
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
