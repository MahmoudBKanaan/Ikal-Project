package com.ikal.ops.organization.dto;

import java.util.UUID;

public record CostCenterResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        String code,
        String nameEn,
        String nameAr,
        String status
) {
}
