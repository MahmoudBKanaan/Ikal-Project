package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletServiceArea;
import com.ikal.ops.outlet.domain.ServiceAreaStatus;
import com.ikal.ops.outlet.domain.ServiceAreaType;
import java.math.BigDecimal;
import java.util.UUID;

public record OutletServiceAreaResponse(
        UUID id,
        UUID outletId,
        String nameEn,
        String nameAr,
        String city,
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
) {
    public static OutletServiceAreaResponse from(OutletServiceArea area) {
        return new OutletServiceAreaResponse(
                area.getId(),
                area.getOutletId(),
                area.getNameEn(),
                area.getNameAr(),
                area.getCity(),
                area.getCityId(),
                area.getNeighborhoodId(),
                area.getAreaType(),
                area.getRadiusKm(),
                area.getCenterLatitude(),
                area.getCenterLongitude(),
                area.getGeoJson(),
                area.isPickupEnabled(),
                area.isDeliveryEnabled(),
                area.getSalesChannelId(),
                area.getDeliveryFee(),
                area.getMinimumOrderAmount(),
                area.getStatus(),
                area.getVersion());
    }
}
