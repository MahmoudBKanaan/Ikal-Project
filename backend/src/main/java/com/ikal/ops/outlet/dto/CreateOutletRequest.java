package com.ikal.ops.outlet.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.outlet.domain.OutletType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Create outlet request (SKB §18.4).
 *
 * <p><strong>Ensure an outlet can exist without legal entity data.</strong> {@code legalEntityId}
 * is not required. {@code brandId} is required.
 */
public record CreateOutletRequest(
        @NotNull UUID ikalCompanyId,
        @NotNull UUID brandId,
        UUID legalEntityId,
        @NotBlank @NoControlCharacters String nameEn,
        @NotBlank @NoControlCharacters String nameAr,
        @NotNull OutletType outletType,
        @NoControlCharacters String city,
        UUID cityId,
        UUID neighborhoodId,
        @NoControlCharacters String addressEn,
        @NoControlCharacters String addressAr,
        BigDecimal latitude,
        BigDecimal longitude
) {
    public CreateOutletRequest(
            UUID ikalCompanyId, UUID brandId, UUID legalEntityId, String nameEn,
            String nameAr, OutletType outletType, String city, String addressEn,
            String addressAr, BigDecimal latitude, BigDecimal longitude) {
        this(ikalCompanyId, brandId, legalEntityId, nameEn, nameAr, outletType,
                city, null, null, addressEn, addressAr, latitude, longitude);
    }

    public CreateOutletCommand toCommand() {
        return new CreateOutletCommand(
                ikalCompanyId,
                brandId,
                legalEntityId,
                nameEn,
                nameAr,
                outletType,
                city,
                cityId,
                neighborhoodId,
                addressEn,
                addressAr,
                latitude,
                longitude);
    }
}
