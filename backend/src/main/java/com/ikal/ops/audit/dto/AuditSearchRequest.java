package com.ikal.ops.audit.dto;

import com.ikal.ops.common.api.PageSizeEnforcer;
import java.time.Instant;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record AuditSearchRequest(
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        UUID actorUserId,
        String action,
        String resourceType,
        UUID resourceId,
        UUID requestId,
        String correlationId,
        Instant createdFrom,
        Instant createdTo,
        Integer limit,
        Integer offset
) {

    public AuditSearchRequest(
            UUID ikalCompanyId, UUID legalEntityId, UUID brandId, UUID actorUserId,
            String action, String resourceType, UUID resourceId, UUID requestId,
            Instant createdFrom, Instant createdTo, Integer limit, Integer offset) {
        this(ikalCompanyId, legalEntityId, brandId, actorUserId, action, resourceType,
                resourceId, requestId, null, createdFrom, createdTo, limit, offset);
    }

    public AuditSearchRequest(
            UUID ikalCompanyId, UUID legalEntityId, UUID actorUserId, String action,
            String resourceType, UUID resourceId, UUID requestId, Instant createdFrom,
            Instant createdTo, Integer limit, Integer offset) {
        this(ikalCompanyId, legalEntityId, null, actorUserId, action, resourceType,
                resourceId, requestId, null, createdFrom, createdTo, limit, offset);
    }

    private static final int DEFAULT_LIMIT = 50;

    public AuditSearchRequest {
        action = optionalText(action);
        resourceType = optionalText(resourceType);
        correlationId = optionalText(correlationId);
        if (correlationId != null && correlationId.length() > 180) {
            throw new IllegalArgumentException("correlationId must not exceed 180 characters");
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

    private static void validateRange(Instant createdFrom, Instant createdTo) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must be before or equal to createdTo");
        }
    }
}
