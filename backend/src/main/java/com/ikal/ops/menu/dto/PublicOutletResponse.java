package com.ikal.ops.menu.dto;

import com.ikal.ops.outlet.domain.OutletType;
import java.math.BigDecimal;
import java.util.UUID;

/** Anonymous-safe active outlet projection for location and serviceability selection. */
public record PublicOutletResponse(
        UUID id,
        String nameEn,
        String nameAr,
        String displayName,
        OutletType outletType,
        String city,
        String addressEn,
        String addressAr,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean isDefault) {}
