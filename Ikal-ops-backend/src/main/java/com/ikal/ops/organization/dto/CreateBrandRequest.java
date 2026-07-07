package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateBrandRequest(
        @NotNull UUID ikalCompanyId,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotBlank String brandCode,
        @NotNull BrandType brandType,
        BrandPositioning positioning,
        String descriptionEn,
        String descriptionAr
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
                descriptionAr);
    }
}
