package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletType;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Service command to create an outlet.
 *
 * <p><strong>Ensure an outlet can exist without legal entity data.</strong> {@code legalEntityId}
 * is optional (SKB §18.4).
 */
public record CreateOutletCommand(
        UUID ikalCompanyId,
        UUID brandId,
        UUID legalEntityId,
        String nameEn,
        String nameAr,
        OutletType outletType,
        String city,
        String addressEn,
        String addressAr,
        BigDecimal latitude,
        BigDecimal longitude
) {
}
