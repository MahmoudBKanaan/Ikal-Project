package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import java.util.UUID;

public record BrandResponse(
        UUID id,
        UUID ikalCompanyId,
        String nameEn,
        String nameAr,
        String brandCode,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        BrandStatus status
) {

    public static BrandResponse from(Brand brand) {
        return new BrandResponse(
                brand.getId(),
                brand.getIkalCompanyId(),
                brand.getNameEn(),
                brand.getNameAr(),
                brand.getBrandCode(),
                brand.getBrandType(),
                brand.getPositioning(),
                brand.getDescriptionEn(),
                brand.getDescriptionAr(),
                brand.getStatus());
    }
}
