package com.ikal.ops.audit.api;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.service.AuditQueryService;
import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

    private final AuditQueryService auditQueryService;
    private final AuditService auditService;

    public AuditController(AuditQueryService auditQueryService, AuditService auditService) {
        this.auditQueryService = auditQueryService;
        this.auditService = auditService;
    }

    @PostMapping("/events/search")
    public ApiResponse<List<AuditEventResponse>> searchAuditEvents(@RequestBody AuditSearchRequest request) {
        List<AuditEventResponse> response = auditQueryService.searchAuditEvents(request);
        auditService.recordSensitiveRead("audit_event_search", null);
        return success(response);
    }

    @GetMapping("/events/{id}")
    public ApiResponse<AuditEventResponse> getAuditEvent(@PathVariable UUID id) {
        AuditEventResponse response = auditQueryService.getAuditEvent(id)
                .orElseThrow(() -> new IllegalArgumentException("Audit event not found"));
        auditService.recordSensitiveRead("audit_event", id);
        return success(response);
    }

    @PostMapping("/security-events/search")
    public ApiResponse<List<SecurityEventResponse>> searchSecurityEvents(@RequestBody SecurityEventSearchRequest request) {
        List<SecurityEventResponse> response = auditQueryService.searchSecurityEvents(request);
        auditService.recordSensitiveRead("security_event_search", null);
        return success(response);
    }

    private static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(data, context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
