package com.ikal.ops.audit.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.dto.SecurityAlertPreviewResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.UnpagedManagementList;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class AuditLogIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmAuditViewerRouteSurface() {
        assertThat(AuditController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/audit");
        Map<String, Route> routes = Map.of(
                "searchAuditEvents", new Route(GetMapping.class, "/events", "audit.read"),
                "getAuditEvent", new Route(GetMapping.class, "/events/{id}", "audit.read"),
                "searchSecurityEvents", new Route(PostMapping.class, "/security-events/search", "audit.security.read"),
                "listSecurityEvents", new Route(GetMapping.class, "/security-events", "audit.security.read"),
                "listUnresolvedSecurityAlerts", new Route(GetMapping.class, "/security-events/alerts",
                        "audit.security.read"),
                "resolveSecurityEvent", new Route(PostMapping.class, "/security-events/{id}/resolve",
                        "audit.security_event.resolve"));
        routes.forEach(AuditLogIfmApiContractTest::assertRoute);
        Method searchAuditEvents = Arrays.stream(AuditController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("searchAuditEvents"))
                .findFirst().orElseThrow();
        assertThat(searchAuditEvents.getAnnotation(UnpagedManagementList.class)).isNotNull();
        Method listSecurityEvents = Arrays.stream(AuditController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("listSecurityEvents"))
                .findFirst().orElseThrow();
        assertThat(listSecurityEvents.getAnnotation(UnpagedManagementList.class)).isNotNull();
        Method export = Arrays.stream(AuditController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("exportAuditEvents"))
                .findFirst().orElseThrow();
        assertThat(export.getAnnotation(PostMapping.class).value()).containsExactly("/events/exports");
        assertThat(export.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('audit.read') and hasAuthority('audit.export')");
    }

    @Test
    void ifmAuditContractsProvideTraceabilityFiltersAndResolutionMetadata() {
        assertThat(componentNames(AuditSearchRequest.class)).contains("ikalCompanyId",
                "legalEntityId", "brandId", "actorUserId", "action", "resourceType",
                "resourceId", "requestId", "correlationId", "createdFrom", "createdTo", "limit", "offset");
        assertThat(componentNames(AuditEventResponse.class)).contains("id", "ikalCompanyId",
                "legalEntityId", "brandId", "actorUserId", "action", "resourceType",
                "resourceId", "ipAddress", "userAgent", "requestId", "correlationId",
                "detailsJson", "createdAt", "actorDisplayNameEn", "actorDisplayNameAr",
                "companyDisplayNameEn", "companyDisplayNameAr", "legalEntityDisplayNameEn",
                "legalEntityDisplayNameAr", "brandDisplayNameEn", "brandDisplayNameAr",
                "resourceDisplayNameEn", "resourceDisplayNameAr");
        assertThat(componentNames(SecurityEventSearchRequest.class)).contains("ikalCompanyId",
                "actorUserId", "eventType", "riskLevel", "status", "requestId",
                "unresolvedOnly", "createdFrom", "createdTo", "limit", "offset");
        assertThat(componentNames(SecurityEventResponse.class)).contains("id", "ikalCompanyId",
                "actorUserId", "eventType", "riskLevel", "requestId", "detailsJson",
                "createdAt", "resolvedAt", "resolvedBy", "actorDisplayName", "actorEmail",
                "resolverDisplayName", "resolverEmail");
        assertThat(componentNames(SecurityAlertPreviewResponse.class))
                .containsExactly("id", "eventType", "riskLevel", "createdAt");
        assertThat(componentNames(PageResponse.class)).contains("content", "page", "size",
                "totalElements", "totalPages", "hasNext", "hasPrevious");
    }

    @Test
    void ifmAuditViewerEnforcesScopeRedactionPaginationAndAppendOnlyRules() throws Exception {
        String query = source("audit/service/AuditQueryService.java");
        String resolution = source("audit/service/SecurityEventResolutionService.java");
        String masker = source("audit/domain/AuditDetailsMasker.java");
        String auditEvent = source("audit/domain/AuditEvent.java");
        String securityEvent = source("audit/domain/SecurityEvent.java");
        String auditRequest = source("audit/dto/AuditSearchRequest.java");

        assertThat(query).contains("RequiredScope.ikalCompany(requestedCompanyId)",
                "RequiredScope.legalEntity(request.legalEntityId())",
                "RequiredScope.brand(request.brandId())", "user.ikalCompanyId()",
                "WHERE se.id = ? AND se.ikal_company_id = ?");
        assertThat(resolution).contains("audit.security_event.resolve",
                "RequiredScope.ikalCompany(currentUser.ikalCompanyId())",
                "markResolved(currentUser.userId(), reason)");
        assertThat(masker).contains("REDACTED");
        assertThat(auditRequest).contains("PageSizeEnforcer");
        assertThat(auditEvent).doesNotContain("public void update", "public void delete");
        assertThat(securityEvent).contains("markResolved").doesNotContain("public void delete");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertRoute(String name, Route route) {
        Method method = Arrays.stream(AuditController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
        String[] paths = route.mapping() == GetMapping.class
                ? method.getAnnotation(GetMapping.class).value()
                : method.getAnnotation(PostMapping.class).value();
        assertThat(paths).containsExactly(route.path());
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
