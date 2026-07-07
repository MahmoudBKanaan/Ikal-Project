package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;

public record UpdateBrandCommand(
        String nameEn,
        String nameAr,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        BrandStatus status,
        String statusReason
) {
}
