package com.ikal.ops.order.dto;

import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.outlet.domain.OutletServiceArea;
import java.math.BigDecimal;
import java.util.UUID;

/** Safe explanation of the authoritative delivery-area decision. */
public record DeliveryServiceabilityAssessment(
        boolean deliverable,
        String reasonCode,
        String resolutionStatus,
        UUID cityId,
        UUID neighborhoodId,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean canonicalPairActive,
        UUID matchedServiceAreaId,
        String matchedServiceAreaNameEn,
        String matchedServiceAreaNameAr,
        String matchedAreaType,
        boolean cityMatched,
        boolean neighborhoodMatched,
        boolean geometryMatched,
        BigDecimal radiusKm,
        BigDecimal centerLatitude,
        BigDecimal centerLongitude,
        boolean polygonConfigured) {

    public static DeliveryServiceabilityAssessment unmatched(
            CustomerAddress address, String reason, boolean canonicalPairActive) {
        return new DeliveryServiceabilityAssessment(false, reason,
                address.getLocationResolutionStatus().name(), address.getCityId(),
                address.getNeighborhoodId(), address.getLatitude(), address.getLongitude(),
                canonicalPairActive, null, null, null, null, false, false, false,
                null, null, null, false);
    }

    public static DeliveryServiceabilityAssessment matched(
            CustomerAddress address, OutletServiceArea area) {
        return new DeliveryServiceabilityAssessment(true, "MATCHED_SERVICE_AREA",
                address.getLocationResolutionStatus().name(), address.getCityId(),
                address.getNeighborhoodId(), address.getLatitude(), address.getLongitude(),
                true, area.getId(), area.getNameEn(), area.getNameAr(), area.getAreaType().name(),
                area.getCityId() == null || area.getCityId().equals(address.getCityId()),
                area.getNeighborhoodId() == null
                        || area.getNeighborhoodId().equals(address.getNeighborhoodId()),
                area.getRadiusKm() != null
                        || (area.getGeoJson() != null && !area.getGeoJson().isBlank()),
                area.getRadiusKm(), area.getCenterLatitude(), area.getCenterLongitude(),
                area.getGeoJson() != null && !area.getGeoJson().isBlank());
    }
}
