package com.ikal.ops.organization.dto;

import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        UUID parentId,
        String code,
        String nameEn,
        String nameAr,
        String status
) {
}
