package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.RoleStatus;
import java.util.List;
import java.util.UUID;

public record RoleDetailResponse(UUID id, UUID ikalCompanyId, String code,
        String nameEn, String nameAr, RoleStatus status,
        List<PermissionResponse> permissions) {
    public RoleDetailResponse { permissions = List.copyOf(permissions); }
}
