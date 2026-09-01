package com.ikal.ops.audit.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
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
        String detailsJson,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant resolvedAt,
        UUID resolvedBy,
        String resolutionReason,
        String actorDisplayName,
        String actorEmail,
        String resolverDisplayName,
        String resolverEmail
) {
    public SecurityEventResponse(
            UUID id, UUID ikalCompanyId, UUID actorUserId, String eventType, String riskLevel,
            String ipAddress, String userAgent, UUID requestId, String detailsJson,
            Instant createdAt, Instant resolvedAt, UUID resolvedBy, String resolutionReason) {
        this(id, ikalCompanyId, actorUserId, eventType, riskLevel, ipAddress, userAgent,
                requestId, detailsJson, createdAt, resolvedAt, resolvedBy, resolutionReason,
                null, null, null, null);
    }

    public SecurityEventResponse(
            UUID id, UUID ikalCompanyId, UUID actorUserId, String eventType, String riskLevel,
            String ipAddress, String userAgent, UUID requestId, String detailsJson,
            Instant createdAt, Instant resolvedAt, UUID resolvedBy) {
        this(id, ikalCompanyId, actorUserId, eventType, riskLevel, ipAddress, userAgent,
                requestId, detailsJson, createdAt, resolvedAt, resolvedBy, null);
    }

    public SecurityEventResponse(
            UUID id, UUID ikalCompanyId, UUID actorUserId, String eventType, String riskLevel,
            String ipAddress, String userAgent, UUID requestId, Instant createdAt,
            Instant resolvedAt, UUID resolvedBy) {
        this(id, ikalCompanyId, actorUserId, eventType, riskLevel, ipAddress, userAgent,
                requestId, null, createdAt, resolvedAt, resolvedBy, null);
    }
}
