package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerAddress;
import java.math.BigDecimal;
import java.util.UUID;

public record CustomerAddressResponse(
        UUID id,
        String label,
        String city,
        String district,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean defaultAddress) {

    public static CustomerAddressResponse from(CustomerAddress address) {
        return new CustomerAddressResponse(
                address.getId(), address.getLabel(), address.getCity(), address.getDistrict(),
                address.getAddressLine(), address.getLatitude(), address.getLongitude(),
                address.isDefaultAddress());
    }
}
