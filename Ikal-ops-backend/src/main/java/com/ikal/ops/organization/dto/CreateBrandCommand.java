package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandType;
import java.util.UUID;

public record CreateBrandCommand(
        UUID ikalCompanyId,
        String nameEn,
        String nameAr,
        String brandCode,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr
) {
}
