package com.ikal.ops.security.dto;

import com.ikal.ops.security.ScopeType;
import java.util.UUID;

public record AccessScopeResponse(
        UUID id,
        UUID ikalCompanyId,
        ScopeType scopeType,
        UUID scopeId,
        String nameEn,
        String nameAr
) {
}
