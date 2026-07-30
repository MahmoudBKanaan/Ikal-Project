package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerAddress;
import java.math.BigDecimal;
import java.util.UUID;

public record ManagementCustomerAddressResponse(
        UUID id,
        String label,
        String city,
        String district,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean defaultAddress) {
    private static final String MASKED = "***";

    public static ManagementCustomerAddressResponse from(
            CustomerAddress address, boolean includeSensitive) {
        return new ManagementCustomerAddressResponse(
                address.getId(),
                address.getLabel(),
                includeSensitive ? address.getCity() : MASKED,
                includeSensitive ? address.getDistrict() : MASKED,
                includeSensitive ? address.getAddressLine() : MASKED,
                includeSensitive ? address.getLatitude() : null,
                includeSensitive ? address.getLongitude() : null,
                address.isDefaultAddress());
    }
}
