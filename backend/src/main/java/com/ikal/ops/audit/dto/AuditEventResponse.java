package com.ikal.ops.audit.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        UUID actorUserId,
        String action,
        String resourceType,
        UUID resourceId,
        String ipAddress,
        String userAgent,
        UUID requestId,
        String correlationId,
        String detailsJson,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        String actorDisplayNameEn,
        String actorDisplayNameAr,
        String companyDisplayNameEn,
        String companyDisplayNameAr,
        String legalEntityDisplayNameEn,
        String legalEntityDisplayNameAr,
        String brandDisplayNameEn,
        String brandDisplayNameAr,
        String resourceDisplayNameEn,
        String resourceDisplayNameAr
) {
    public AuditEventResponse(
            UUID id, UUID ikalCompanyId, UUID legalEntityId, UUID brandId,
            UUID actorUserId, String action, String resourceType, UUID resourceId,
            String ipAddress, String userAgent, UUID requestId, String correlationId,
            String detailsJson, Instant createdAt) {
        this(id, ikalCompanyId, legalEntityId, brandId, actorUserId, action, resourceType,
                resourceId, ipAddress, userAgent, requestId, correlationId, detailsJson,
                createdAt, null, null, null, null, null, null, null, null, null, null);
    }

    public AuditEventResponse(
            UUID id, UUID ikalCompanyId, UUID legalEntityId, UUID brandId,
            UUID actorUserId, String action, String resourceType, UUID resourceId,
            String ipAddress, String userAgent, UUID requestId, String detailsJson,
            Instant createdAt) {
        this(id, ikalCompanyId, legalEntityId, brandId, actorUserId, action, resourceType,
                resourceId, ipAddress, userAgent, requestId,
                requestId == null ? null : requestId.toString(), detailsJson, createdAt);
    }

    public AuditEventResponse(
            UUID id, UUID ikalCompanyId, UUID legalEntityId, UUID actorUserId, String action,
            String resourceType, UUID resourceId, String ipAddress, String userAgent,
            UUID requestId, String detailsJson, Instant createdAt) {
        this(id, ikalCompanyId, legalEntityId, null, actorUserId, action, resourceType,
                resourceId, ipAddress, userAgent, requestId,
                requestId == null ? null : requestId.toString(), detailsJson, createdAt);
    }
}
