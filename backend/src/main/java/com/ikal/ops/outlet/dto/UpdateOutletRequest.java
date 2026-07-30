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
        String addressEn,
        String addressAr,
        BigDecimal latitude,
        BigDecimal longitude,
        OutletStatus status,
        String statusReason
) {
    public UpdateOutletCommand toCommand() {
        return new UpdateOutletCommand(
                nameEn, nameAr, outletType, legalEntityId, clearLegalEntity, city,
                addressEn, addressAr, latitude, longitude, status, statusReason);
    }
}
