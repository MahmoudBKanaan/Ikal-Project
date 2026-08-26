package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import java.util.UUID;

/**
 * Brand API response (SKB §18.3).
 *
 * <p><strong>Ensure a brand can exist without legal entity data.</strong> {@code legalEntityId}
 * may be null.
 */
public record BrandResponse(
        UUID id,
        UUID ikalCompanyId,
        /** Null when brand has no legal entity data. */
        UUID legalEntityId,
        String nameEn,
        String nameAr,
        String brandCode,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        BrandStatus status,
        Long version
) {

    public static BrandResponse from(Brand brand) {
        return new BrandResponse(
                brand.getId(),
                brand.getIkalCompanyId(),
                brand.getLegalEntityId(),
                brand.getNameEn(),
                brand.getNameAr(),
                brand.getBrandCode(),
                brand.getBrandType(),
                brand.getPositioning(),
                brand.getDescriptionEn(),
                brand.getDescriptionAr(),
                brand.getStatus(),
                brand.getVersion());
    }
}
