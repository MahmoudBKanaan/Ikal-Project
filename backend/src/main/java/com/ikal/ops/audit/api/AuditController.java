package com.ikal.ops.audit.api;

import com.ikal.ops.analytics.dto.ReportExportResponse;
import com.ikal.ops.analytics.service.ReportExportService;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.dto.SecurityAlertPreviewResponse;
import com.ikal.ops.audit.dto.ResolveSecurityEventRequest;
import com.ikal.ops.audit.service.AuditQueryService;
import com.ikal.ops.audit.service.SecurityEventResolutionService;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.UnpagedManagementList;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

    private final AuditQueryService auditQueryService;
    private final AuditService auditService;
    private final SecurityEventResolutionService securityEventResolutionService;
    private final ReportExportService reportExports;

    @org.springframework.beans.factory.annotation.Autowired
    public AuditController(
            AuditQueryService auditQueryService,
            AuditService auditService,
            SecurityEventResolutionService securityEventResolutionService,
            ReportExportService reportExports) {
        this.auditQueryService = auditQueryService;
        this.auditService = auditService;
        this.securityEventResolutionService = securityEventResolutionService;
        this.reportExports = reportExports;
    }

    public AuditController(
            AuditQueryService auditQueryService,
            AuditService auditService,
            SecurityEventResolutionService securityEventResolutionService) {
        this(auditQueryService, auditService, securityEventResolutionService, null);
    }

    @GetMapping("/events")
    @UnpagedManagementList
    @PreAuthorize("hasAuthority('audit.read')")
    public ApiResponse<List<AuditEventResponse>> searchAuditEvents(
            @RequestParam(required = false) UUID ikalCompanyId,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID actorUserId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) UUID resourceId,
            @RequestParam(required = false) UUID requestId,
            @RequestParam(required = false) String correlationId,
            @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        AuditSearchRequest request = new AuditSearchRequest(
                ikalCompanyId, legalEntityId, brandId, actorUserId, action, resourceType,
                resourceId, requestId, correlationId, createdFrom, createdTo, limit, offset);
        List<AuditEventResponse> response = auditQueryService.searchAuditEvents(request);
        auditService.recordSensitiveRead("audit_event_search", null);
        return success(response);
    }

    @PostMapping("/events/exports")
    @PreAuthorize("hasAuthority('audit.read') and hasAuthority('audit.export')")
    public ApiResponse<ReportExportResponse> exportAuditEvents(
            CurrentUser currentUser,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody(required = false) AuditSearchRequest request) {
        List<AuditEventResponse> events = auditQueryService.searchAuditEvents(
                request == null
                        ? new AuditSearchRequest(
                                currentUser.ikalCompanyId(), null, null, null, null, null,
                                null, null, null, null, null, 100, 0)
                        : request);
        auditService.recordSensitiveRead("audit_event_export", null);
        if (reportExports == null) throw new IllegalStateException("report exports are unavailable");
        return success(reportExports.create(
                "audit-events", events.size(), "audit.export", idempotencyKey, currentUser));
    }

    @GetMapping("/events/{id}")
    @PreAuthorize("hasAuthority('audit.read')")
    public ApiResponse<AuditEventResponse> getAuditEvent(@PathVariable UUID id) {
        AuditEventResponse response = auditQueryService.getAuditEvent(id)
                .orElseThrow(() -> com.ikal.ops.common.exception.NotFoundOrAccessDeniedException
                        .forResource("audit_event"));
        auditService.recordSensitiveRead("audit_event", id);
        return success(response);
    }

    @PostMapping("/security-events/search")
    @PreAuthorize("hasAuthority('audit.security.read')")
    public ApiResponse<List<SecurityEventResponse>> searchSecurityEvents(@RequestBody SecurityEventSearchRequest request) {
        List<SecurityEventResponse> response = auditQueryService.searchSecurityEvents(request);
        auditService.recordSensitiveRead("security_event_search", null);
        return success(response);
    }

    @GetMapping("/security-events")
    @UnpagedManagementList
    @PreAuthorize("hasAuthority('audit.security.read')")
    public ApiResponse<List<SecurityEventResponse>> listSecurityEvents(
            @RequestParam(required = false) UUID ikalCompanyId,
            @RequestParam(required = false) UUID actorUserId,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID requestId,
            @RequestParam(required = false) Boolean unresolvedOnly,
            @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(
                ikalCompanyId, actorUserId, eventType, riskLevel, status, requestId, unresolvedOnly,
                createdFrom, createdTo, limit, offset);
        List<SecurityEventResponse> response = auditQueryService.searchSecurityEvents(request);
        auditService.recordSensitiveRead("security_event_search", null);
        return success(response);
    }

    @GetMapping("/security-events/alerts")
    @Operation(operationId = "listUnresolvedSecurityAlerts")
    @UnpagedManagementList
    @PreAuthorize("hasAuthority('audit.security.read')")
    public ApiResponse<List<SecurityAlertPreviewResponse>> listUnresolvedSecurityAlerts() {
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(
                null, null, null, null, null, null, true, null, null, 5, 0);
        List<SecurityAlertPreviewResponse> response = auditQueryService
                .searchSecurityEvents(request)
                .stream()
                .map(SecurityAlertPreviewResponse::from)
                .toList();
        auditService.recordSensitiveRead("security_alert_preview", null);
        return success(response);
    }

    @GetMapping("/security-events/{id}")
    @PreAuthorize("hasAuthority('audit.security.read')")
    public ApiResponse<SecurityEventResponse> getSecurityEvent(@PathVariable UUID id) {
        SecurityEventResponse response = auditQueryService.getSecurityEvent(id)
                .orElseThrow(() -> com.ikal.ops.common.exception.NotFoundOrAccessDeniedException
                        .forResource("security_event"));
        auditService.recordSensitiveRead("security_event", id);
        return success(response);
    }

    @PostMapping("/security-events/{id}/resolve")
    @PreAuthorize("hasAuthority('audit.security_event.resolve')")
    public ApiResponse<SecurityEventResponse> resolveSecurityEvent(
            @PathVariable UUID id,
            @Valid @RequestBody ResolveSecurityEventRequest request,
            CurrentUser currentUser) {
        return success(securityEventResolutionService.resolve(id, request.reason(), currentUser));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
