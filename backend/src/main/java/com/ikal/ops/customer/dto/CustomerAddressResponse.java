package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.domain.LocationLocales;
import com.ikal.ops.customer.domain.LocationResolutionStatus;
import com.ikal.ops.customer.domain.SaudiCity;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import java.math.BigDecimal;
import java.util.UUID;

public record CustomerAddressResponse(
        UUID id,
        String label,
        UUID cityId,
        UUID neighborhoodId,
        String city,
        String district,
        String cityAr,
        String cityEn,
        String districtAr,
        String districtEn,
        LocationResolutionStatus locationResolutionStatus,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean defaultAddress) {

    public static CustomerAddressResponse from(CustomerAddress address) {
        return from(address, "en", null, null);
    }

    public static CustomerAddressResponse from(
            CustomerAddress address, String locale, SaudiCity city, SaudiNeighborhood neighborhood) {
        String cityAr = city != null ? city.getNameAr() : null;
        String cityEn = city != null ? city.getNameEn() : address.getCity();
        String districtAr = neighborhood != null ? neighborhood.getNameAr() : null;
        String districtEn = neighborhood != null ? neighborhood.getNameEn() : address.getDistrict();
        boolean arabic = LocationLocales.isArabic(locale);
        String displayCity = arabic && cityAr != null ? cityAr : cityEn;
        String displayDistrict = arabic && districtAr != null ? districtAr : districtEn;
        return new CustomerAddressResponse(
                address.getId(),
                address.getLabel(),
                address.getCityId(),
                address.getNeighborhoodId(),
                displayCity,
                displayDistrict,
                cityAr,
                cityEn,
                districtAr,
                districtEn,
                address.getLocationResolutionStatus(),
                address.getAddressLine(),
                address.getLatitude(),
                address.getLongitude(),
                address.isDefaultAddress());
    }
}
