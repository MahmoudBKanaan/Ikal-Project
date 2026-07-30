package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.RoleStatus;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        UUID ikalCompanyId,
        String code,
        String nameEn,
        String nameAr,
        RoleStatus status
) {
}
