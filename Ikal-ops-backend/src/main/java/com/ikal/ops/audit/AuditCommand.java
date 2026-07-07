package com.ikal.ops.audit;

import java.util.UUID;
import org.springframework.util.StringUtils;

public record AuditCommand(
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID actorUserId,
        String action,
        String resourceType,
        UUID resourceId,
        String detailsJson
) {

    public AuditCommand {
        action = requireText(action, "action is required");
        resourceType = optionalText(resourceType);
        detailsJson = optionalText(detailsJson);
    }

    public static AuditCommand of(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID actorUserId,
            String action,
            String resourceType,
            UUID resourceId) {
        return new AuditCommand(ikalCompanyId, legalEntityId, actorUserId, action, resourceType, resourceId, null);
    }

    public AuditCommand withDetails(String detailsJson) {
        return new AuditCommand(ikalCompanyId, legalEntityId, actorUserId, action, resourceType, resourceId, detailsJson);
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
