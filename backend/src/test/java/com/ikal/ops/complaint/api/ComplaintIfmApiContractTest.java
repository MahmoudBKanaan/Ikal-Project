package com.ikal.ops.complaint.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.complaint.dto.ComplaintReplyResponse;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.complaint.dto.ManagementComplaintDetail;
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
class ComplaintIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmComplaintRouteSurface() {
        assertThat(ManagementComplaintController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/complaints");
        assertRoute("search", GetMapping.class, "", "complaint.read");
        assertRoute("get", GetMapping.class, "/{id}", "complaint.read");
        assertRoute("reply", PostMapping.class, "/{id}/reply", "complaint.manage");
        assertRoute("close", PostMapping.class, "/{id}/close", "complaint.manage");
        assertRoute("assign", PostMapping.class, "/{id}/assign", "complaint.manage");
        assertRoute("unassign", PostMapping.class, "/{id}/unassign", "complaint.manage");
        assertRoute("resolve", PostMapping.class, "/{id}/resolve", "complaint.manage");
        assertRoute("reject", PostMapping.class, "/{id}/reject", "complaint.manage");
        assertRoute("reopen", PostMapping.class, "/{id}/reopen", "complaint.manage");
    }

    @Test
    void ifmComplaintProjectionContainsBoardAndLifecycleFields() {
        assertThat(componentNames(ManagementComplaintSummary.class))
                .contains("id", "customerId", "orderId", "brandId", "category",
                        "subject", "descriptionSnippet", "status", "priority", "assignedTo",
                        "createdAt", "closedAt", "validActions")
                .doesNotContain("description");
        assertThat(componentNames(ManagementComplaintDetail.class)).contains(
                "customerName", "customerEmail", "customerPhone", "attachments",
                "messages", "statusHistory", "validActions", "priority");
        assertThat(componentNames(ComplaintReplyResponse.class))
                .contains("id", "complaintId", "body", "createdAt");
        assertThat(componentNames(PageResponse.class))
                .contains("content", "page", "size", "totalElements", "totalPages",
                        "hasNext", "hasPrevious");
    }

    @Test
    void ifmComplaintOperationsUseScopeAuditPaginationAndTypedFilters() throws Exception {
        String controller = source("complaint/api/ManagementComplaintController.java");
        String detail = source("complaint/service/DefaultManagementComplaintDetailService.java");
        String reply = source("complaint/service/DefaultComplaintReplyService.java");
        String close = source("complaint/service/DefaultComplaintCloseService.java");

        assertThat(controller)
                .contains("PaginationRequest.of", "ComplaintCategory", "ComplaintStatus",
                        "brandId", "customerId", "assignedTo");
        assertThat(detail).contains("RequiredScope.ikalCompany", "RequiredScope.brand",
                "permissionService.require");
        assertThat(reply).contains("RequiredScope.ikalCompany", "RequiredScope.brand",
                "recordComplaintReplied");
        assertThat(close).contains("RequiredScope.ikalCompany", "RequiredScope.brand",
                "recordComplaintClosed");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertRoute(String name,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path, String permission) {
        Method method = Arrays.stream(ManagementComplaintController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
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
