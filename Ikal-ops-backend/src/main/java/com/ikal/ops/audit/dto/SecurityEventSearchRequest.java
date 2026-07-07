package com.ikal.ops.audit.dto;

import java.time.Instant;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record SecurityEventSearchRequest(
        UUID ikalCompanyId,
        UUID actorUserId,
        String eventType,
        String riskLevel,
        UUID requestId,
        Boolean unresolvedOnly,
        Instant createdFrom,
        Instant createdTo,
        Integer limit,
        Integer offset
) {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    public SecurityEventSearchRequest {
        eventType = optionalText(eventType);
        riskLevel = optionalText(riskLevel);
        unresolvedOnly = unresolvedOnly == null ? false : unresolvedOnly;
        validateRange(createdFrom, createdTo);
        limit = normalizeLimit(limit);
        offset = normalizeOffset(offset);
    }

    private static int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be greater than zero");
        }
        return Math.min(limit, MAX_LIMIT);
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

    private static void validateRange(Instant createdFrom, Instant createdTo) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must be before or equal to createdTo");
        }
    }
}
