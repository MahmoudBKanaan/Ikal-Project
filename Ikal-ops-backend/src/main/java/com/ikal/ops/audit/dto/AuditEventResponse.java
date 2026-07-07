package com.ikal.ops.audit.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID actorUserId,
        String action,
        String resourceType,
        UUID resourceId,
        String ipAddress,
        String userAgent,
        UUID requestId,
        String detailsJson,
        Instant createdAt
) {
}
