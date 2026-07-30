package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Outlet API response (SKB §18.4).
 *
 * <p><strong>Ensure an outlet can exist without legal entity data.</strong> {@code legalEntityId}
 * may be null.
 */
public record OutletResponse(
        UUID id,
        UUID ikalCompanyId,
        /** Null when outlet has no legal entity data. */
        UUID legalEntityId,
        UUID brandId,
        String nameEn,
        String nameAr,
        OutletType outletType,
        String city,
        String addressEn,
        String addressAr,
        BigDecimal latitude,
        BigDecimal longitude,
        OutletStatus status
) {

    public static OutletResponse from(Outlet outlet) {
        return new OutletResponse(
                outlet.getId(),
                outlet.getIkalCompanyId(),
                outlet.getLegalEntityId(),
                outlet.getBrandId(),
                outlet.getNameEn(),
                outlet.getNameAr(),
                outlet.getOutletType(),
                outlet.getCity(),
                outlet.getAddressEn(),
                outlet.getAddressAr(),
                outlet.getLatitude(),
                outlet.getLongitude(),
                outlet.getStatus());
    }
}
