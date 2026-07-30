package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import java.util.UUID;

/**
 * Service command to update a brand.
 *
 * <p><strong>Ensure {@code Brand} can link to a legal entity when needed.</strong> Non-null {@code
 * legalEntityId} assigns the link; {@code clearLegalEntity} removes it; both false/null leaves the
 * existing link unchanged.
 */
public record UpdateBrandCommand(
        String nameEn,
        String nameAr,
        BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        BrandStatus status,
        String statusReason,
        UUID legalEntityId,
        boolean clearLegalEntity
) {
}
