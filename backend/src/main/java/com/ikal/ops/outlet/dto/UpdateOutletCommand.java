package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import java.math.BigDecimal;
import java.util.UUID;

public record UpdateOutletCommand(
        String nameEn,
        String nameAr,
        OutletType outletType,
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
    public UpdateOutletCommand(
            String nameEn, String nameAr, OutletType outletType, UUID legalEntityId,
            boolean clearLegalEntity, String city, String addressEn, String addressAr,
            BigDecimal latitude, BigDecimal longitude, OutletStatus status,
            String statusReason, Boolean defaultOutlet) {
        this(nameEn, nameAr, outletType, legalEntityId, clearLegalEntity, city,
                null, null, addressEn, addressAr, latitude, longitude, status,
                statusReason, defaultOutlet);
    }
}
