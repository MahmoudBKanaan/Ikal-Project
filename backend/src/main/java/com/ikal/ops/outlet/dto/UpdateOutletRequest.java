package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record UpdateOutletRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotNull OutletType outletType,
        UUID legalEntityId,
        boolean clearLegalEntity,
        String city,
        UUID cityId,
        UUID neighborhoodId,
        String addressEn,
        String addressAr,
        BigDecimal latitude,
        BigDecimal longitude,
        OutletStatus status,
        String statusReason,
        Boolean defaultOutlet
) {
    public UpdateOutletRequest(
            String nameEn, String nameAr, OutletType outletType, UUID legalEntityId,
            boolean clearLegalEntity, String city, String addressEn, String addressAr,
            BigDecimal latitude, BigDecimal longitude, OutletStatus status,
            String statusReason, Boolean defaultOutlet) {
        this(nameEn, nameAr, outletType, legalEntityId, clearLegalEntity, city,
                null, null, addressEn, addressAr, latitude, longitude, status,
                statusReason, defaultOutlet);
    }
    public UpdateOutletCommand toCommand() {
        return new UpdateOutletCommand(
                nameEn, nameAr, outletType, legalEntityId, clearLegalEntity, city, cityId, neighborhoodId,
                addressEn, addressAr, latitude, longitude, status, statusReason, defaultOutlet);
    }
}
