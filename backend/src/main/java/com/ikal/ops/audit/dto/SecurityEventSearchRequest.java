package com.ikal.ops.audit.dto;

import com.ikal.ops.common.api.PageSizeEnforcer;
import java.time.Instant;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record SecurityEventSearchRequest(
        UUID ikalCompanyId,
        UUID actorUserId,
        String eventType,
        String riskLevel,
        String status,
        UUID requestId,
        Boolean unresolvedOnly,
        Instant createdFrom,
        Instant createdTo,
        Integer limit,
        Integer offset
) {

    public SecurityEventSearchRequest(
            UUID ikalCompanyId, UUID actorUserId, String eventType, String riskLevel,
            UUID requestId, Boolean unresolvedOnly, Instant createdFrom, Instant createdTo,
            Integer limit, Integer offset) {
        this(ikalCompanyId, actorUserId, eventType, riskLevel, null, requestId, unresolvedOnly,
                createdFrom, createdTo, limit, offset);
    }

    private static final int DEFAULT_LIMIT = 50;

    public SecurityEventSearchRequest {
        eventType = optionalText(eventType);
        riskLevel = optionalText(riskLevel);
        status = normalizeStatus(status);
        unresolvedOnly = unresolvedOnly == null ? false : unresolvedOnly;
        if (unresolvedOnly && "RESOLVED".equals(status)) {
            throw new IllegalArgumentException("unresolvedOnly conflicts with RESOLVED status");
        }
        validateRange(createdFrom, createdTo);
        limit = normalizeLimit(limit);
        offset = normalizeOffset(offset);
    }

    private static int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        return PageSizeEnforcer.enforceDefaultLimit(limit);
    }

    private static int normalizeOffset(Integer offset) {
        if (offset == null) {
            return 0;
        }
        if (offset < 0) {
            throw new IllegalArgumentException("offset must not be negative");
        }
        return offset;
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String normalizeStatus(String value) {
        String normalized = optionalText(value);
        if (normalized == null) {
            return null;
        }
        normalized = normalized.toUpperCase(java.util.Locale.ROOT);
        if (!normalized.equals("OPEN") && !normalized.equals("RESOLVED")) {
            throw new IllegalArgumentException("status must be OPEN or RESOLVED");
        }
        return normalized;
    }

    private static void validateRange(Instant createdFrom, Instant createdTo) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must be before or equal to createdTo");
        }
    }
}
