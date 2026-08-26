package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandStatus;
import java.util.UUID;

/** Selector-safe brand projection for scoped management lists. */
public record BrandSummary(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        String legalEntityNameEn,
        String legalEntityNameAr,
        String nameEn,
        String nameAr,
        String brandCode,
        BrandStatus status) {

    public static BrandSummary from(
            BrandResponse response, String legalEntityNameEn, String legalEntityNameAr) {
        return new BrandSummary(response.id(), response.ikalCompanyId(), response.legalEntityId(),
                legalEntityNameEn, legalEntityNameAr,
                response.nameEn(), response.nameAr(), response.brandCode(), response.status());
    }
}
