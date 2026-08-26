package com.ikal.ops.outlet.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.outlet.domain.ServiceAreaStatus;
import com.ikal.ops.outlet.domain.ServiceAreaType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record UpsertOutletServiceAreaRequest(
        @NotBlank @NoControlCharacters String nameEn,
        @NotBlank @NoControlCharacters String nameAr,
        @NoControlCharacters String city,
        UUID cityId,
        UUID neighborhoodId,
        ServiceAreaType areaType,
        BigDecimal radiusKm,
        BigDecimal centerLatitude,
        BigDecimal centerLongitude,
        String geoJson,
        boolean pickupEnabled,
        boolean deliveryEnabled,
        UUID salesChannelId,
        BigDecimal deliveryFee,
        BigDecimal minimumOrderAmount,
        ServiceAreaStatus status,
        Long version
) {}
