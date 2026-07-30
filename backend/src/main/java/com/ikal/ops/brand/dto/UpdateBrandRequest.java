package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Update brand request.
 *
 * <p><strong>Ensure {@code Brand} can link to a legal entity when needed.</strong> Non-null {@code
 * legalEntityId} assigns the link; {@code clearLegalEntity=true} removes it; otherwise the
 * existing link is left unchanged.
 */
public record UpdateBrandRequest(
        @NotBlank @NoControlCharacters String nameEn,
        @NotBlank @NoControlCharacters String nameAr,
        @NotNull BrandType brandType,
        BrandPositioning positioning,
        @NoControlCharacters String descriptionEn,
        @NoControlCharacters String descriptionAr,
        BrandStatus status,
        @NoControlCharacters String statusReason,
        UUID legalEntityId,
        boolean clearLegalEntity
) {

    public UpdateBrandCommand toCommand() {
        return new UpdateBrandCommand(
                nameEn,
                nameAr,
                brandType,
                positioning,
                descriptionEn,
                descriptionAr,
                status,
                statusReason,
                legalEntityId,
                clearLegalEntity);
    }
}
