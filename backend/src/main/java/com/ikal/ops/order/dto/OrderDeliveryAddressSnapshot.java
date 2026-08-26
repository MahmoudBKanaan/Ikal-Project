package com.ikal.ops.order.dto;

import com.ikal.ops.customer.domain.CustomerAddress;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Immutable delivery destination copied from an address owned by the ordering customer. */
public record OrderDeliveryAddressSnapshot(
        UUID addressId,
        String label,
        UUID cityId,
        UUID neighborhoodId,
        String city,
        String district,
        String cityNameAr,
        String districtNameAr,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude) {
    public OrderDeliveryAddressSnapshot {
        Objects.requireNonNull(addressId, "addressId is required");
        Objects.requireNonNull(label, "label is required");
        Objects.requireNonNull(city, "city is required");
        Objects.requireNonNull(district, "district is required");
        Objects.requireNonNull(addressLine, "addressLine is required");
    }

    public static OrderDeliveryAddressSnapshot from(CustomerAddress address) {
        return from(address, address.getCity(), address.getDistrict(), null, null);
    }

    public static OrderDeliveryAddressSnapshot from(
            CustomerAddress address,
            String cityNameEn,
            String districtNameEn,
            String cityNameAr,
            String districtNameAr) {
        Objects.requireNonNull(address, "address is required");
        return new OrderDeliveryAddressSnapshot(
                address.getId(),
                address.getLabel(),
                address.getCityId(),
                address.getNeighborhoodId(),
                cityNameEn,
                districtNameEn,
                cityNameAr,
                districtNameAr,
                address.getAddressLine(),
                address.getLatitude(),
                address.getLongitude());
    }
}
