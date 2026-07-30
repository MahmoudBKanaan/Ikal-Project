package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandType;
import java.util.UUID;

/**
 * Service command to create a brand.
 *
 * <p><strong>Ensure a brand can exist without legal entity data.</strong> {@code legalEntityId} is
 * optional (SKB §18.3).
 */
public record CreateBrandCommand(
        UUID ikalCompanyId,
        String nameEn,
        String nameAr,
        String brandCode,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        UUID legalEntityId
) {
}
