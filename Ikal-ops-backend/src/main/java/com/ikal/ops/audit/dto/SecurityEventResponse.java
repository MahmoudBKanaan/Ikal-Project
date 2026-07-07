package com.ikal.ops.audit.dto;

import java.time.Instant;
import java.util.UUID;

public record SecurityEventResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID actorUserId,
        String eventType,
        String riskLevel,
        String ipAddress,
        String userAgent,
        UUID requestId,
        Instant createdAt,
        Instant resolvedAt,
        UUID resolvedBy
) {
}
