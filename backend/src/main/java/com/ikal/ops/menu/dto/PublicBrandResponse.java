package com.ikal.ops.menu.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandType;

public record PublicBrandResponse(
        String brandCode,
        String nameEn,
        String nameAr,
        String displayName,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        String displayDescription) {
}
