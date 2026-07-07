package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateBrandRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotNull BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr,
        BrandStatus status,
        String statusReason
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
                statusReason);
    }
}
