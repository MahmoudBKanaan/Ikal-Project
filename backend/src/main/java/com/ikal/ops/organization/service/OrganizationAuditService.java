package com.ikal.ops.organization.service;

import com.ikal.ops.audit.AuditService;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Service-layer owner for organization audit events while legacy operations are consolidated. */
@Service
public class OrganizationAuditService {
    private final AuditService auditService;

    public OrganizationAuditService(AuditService auditService) {
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    public void recordSensitiveRead(String resourceType, UUID resourceId) {
        auditService.recordSensitiveRead(resourceType, resourceId);
    }

    public void recordSensitiveWrite(String resourceType, UUID resourceId) {
        auditService.recordSensitiveWrite(resourceType, resourceId);
    }
}
