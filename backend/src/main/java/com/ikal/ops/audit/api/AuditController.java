package com.ikal.ops.audit.api;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.service.AuditQueryService;
import com.ikal.ops.audit.service.SecurityEventResolutionService;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

    private final AuditQueryService auditQueryService;
    private final AuditService auditService;
    private final SecurityEventResolutionService securityEventResolutionService;

    public AuditController(
            AuditQueryService auditQueryService,
            AuditService auditService,
            SecurityEventResolutionService securityEventResolutionService) {
        this.auditQueryService = auditQueryService;
        this.auditService = auditService;
        this.securityEventResolutionService = securityEventResolutionService;
    }

    @PostMapping("/events/search")
    @PreAuthorize("hasAuthority('audit.read')")
    public ApiResponse<List<AuditEventResponse>> searchAuditEvents(@RequestBody AuditSearchRequest request) {
        List<AuditEventResponse> response = auditQueryService.searchAuditEvents(request);
        auditService.recordSensitiveRead("audit_event_search", null);
        return success(response);
    }

    @GetMapping("/events")
    @PreAuthorize("hasAuthority('audit.read')")
    public ApiResponse<List<AuditEventResponse>> listAuditEvents(
            @RequestParam(required = false) UUID ikalCompanyId,
            @RequestParam(required = false) UUID legalEntityId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID actorUserId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) UUID resourceId,
            @RequestParam(required = false) UUID requestId,
            @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Integer offset) {
        AuditSearchRequest request = new AuditSearchRequest(
                ikalCompanyId, legalEntityId, brandId, actorUserId, action, resourceType,
                resourceId, requestId, createdFrom, createdTo, limit, offset);
        List<AuditEventResponse> response = auditQueryService.searchAuditEvents(request);
        auditService.recordSensitiveRead("audit_event_search", null);
        return success(response);
    }

    @GetMapping("/events/{id}")
    @PreAuthorize("hasAuthority('audit.read')")
    public ApiResponse<AuditEventResponse> getAuditEvent(@PathVariable UUID id) {
        AuditEventResponse response = auditQueryService.getAuditEvent(id)
                .orElseThrow(() -> new IllegalArgumentException("Audit event not found"));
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

    @PostMapping("/security-events/{id}/resolve")
    @PreAuthorize("hasAuthority('audit.security_event.resolve')")
    public ApiResponse<SecurityEventResponse> resolveSecurityEvent(
            @PathVariable UUID id, CurrentUser currentUser) {
        return success(securityEventResolutionService.resolve(id, currentUser));
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
