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
        /** Optional; null is valid — outlet can exist without legal entity data. */
        UUID legalEntityId,
        @NotBlank @NoControlCharacters String nameEn,
        @NotBlank @NoControlCharacters String nameAr,
        @NotNull OutletType outletType,
        @NoControlCharacters String city,
        @NoControlCharacters String addressEn,
        @NoControlCharacters String addressAr,
        BigDecimal latitude,
        BigDecimal longitude
) {

    public CreateOutletCommand toCommand() {
        return new CreateOutletCommand(
                ikalCompanyId,
                brandId,
                legalEntityId,
                nameEn,
                nameAr,
                outletType,
                city,
                addressEn,
                addressAr,
                latitude,
                longitude);
    }
}
