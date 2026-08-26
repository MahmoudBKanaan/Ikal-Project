package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.DeliveryGeometryType;
import com.ikal.ops.delivery.domain.DeliveryZone;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryZoneResponse(UUID id, UUID outletId, String code, String nameEn, String nameAr,
        DeliveryGeometryType geometryType, BigDecimal centerLatitude, BigDecimal centerLongitude,
        BigDecimal radiusKm, String geoJson, String deliveryFee, String minimumOrder,
        int estimatedMinutes, String currency, DeliveryZoneStatus status, long version) {
    public static DeliveryZoneResponse from(DeliveryZone zone) {
        return new DeliveryZoneResponse(zone.getId(), zone.getOutletId(), zone.getCode(),
                zone.getNameEn(), zone.getNameAr(), zone.getGeometryType(), zone.getCenterLatitude(),
                zone.getCenterLongitude(), zone.getRadiusKm(), zone.getGeoJson(),
                zone.getDeliveryFee().toPlainString(), zone.getMinimumOrder().toPlainString(),
                zone.getEstimatedMinutes(), zone.getCurrency(), zone.getStatus(), zone.getVersion());
    }
}
