package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerAddress;
import java.math.BigDecimal;
import java.util.UUID;

public record ManagementCustomerAddressResponse(
        UUID id,
        String label,
        UUID cityId,
        UUID neighborhoodId,
        String canonicalCityNameAr,
        String canonicalCityNameEn,
        String canonicalNeighborhoodNameAr,
        String canonicalNeighborhoodNameEn,
        String city,
        String district,
        String locationResolutionStatus,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean defaultAddress) {
    private static final String MASKED = "***";

    public static ManagementCustomerAddressResponse from(
            CustomerAddress address, boolean includeSensitive,
            String canonicalCityNameAr, String canonicalCityNameEn,
            String canonicalNeighborhoodNameAr, String canonicalNeighborhoodNameEn) {
        return new ManagementCustomerAddressResponse(
                address.getId(),
                address.getLabel(),
                address.getCityId(),
                address.getNeighborhoodId(),
                canonicalCityNameAr,
                canonicalCityNameEn,
                canonicalNeighborhoodNameAr,
                canonicalNeighborhoodNameEn,
                includeSensitive ? address.getCity() : MASKED,
                includeSensitive ? address.getDistrict() : MASKED,
                address.getLocationResolutionStatus().name(),
                includeSensitive ? address.getAddressLine() : MASKED,
                includeSensitive ? address.getLatitude() : null,
                includeSensitive ? address.getLongitude() : null,
                address.isDefaultAddress());
    }
}
