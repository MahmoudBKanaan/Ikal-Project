package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Create brand request (SKB §18.3).
 *
 * <p><strong>Ensure a brand can exist without legal entity data.</strong> {@code legalEntityId} is
 * not required. Set it only when tax/accounting requires a link.
 * <p><strong>Ensure {@code Brand} can link to a legal entity when needed.</strong>
 */
public record CreateBrandRequest(
        @NotNull UUID ikalCompanyId,
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String nameEn,
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String nameAr,
        @NotBlank @NoControlCharacters @CodePointLength(min = 1, max = 50) String brandCode,
        @NotNull BrandType brandType,
        BrandPositioning positioning,
        @NoControlCharacters @CodePointLength(max = 2000) String descriptionEn,
        @NoControlCharacters @CodePointLength(max = 2000) String descriptionAr,
        /** Optional; null is valid — brand can exist without legal entity data. */
        UUID legalEntityId
) {

    public CreateBrandCommand toCommand() {
        return new CreateBrandCommand(
                ikalCompanyId,
                nameEn,
                nameAr,
                brandCode,
                brandType,
                positioning,
                descriptionEn,
                descriptionAr,
                legalEntityId);
    }
}
