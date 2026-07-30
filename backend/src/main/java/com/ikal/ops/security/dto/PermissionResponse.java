package com.ikal.ops.security.dto;

import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String code,
        String domain,
        String resource,
        String action,
        String descriptionEn,
        String descriptionAr
) {
}
