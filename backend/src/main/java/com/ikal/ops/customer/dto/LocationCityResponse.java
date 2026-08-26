package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.SaudiCity;
import java.util.UUID;

public record LocationCityResponse(
        UUID id,
        String officialCode,
        String name,
        String nameAr,
        String nameEn) {

    public static LocationCityResponse from(SaudiCity city, String locale) {
        return new LocationCityResponse(
                city.getId(),
                city.getOfficialCode(),
                city.localizedName(locale),
                city.getNameAr(),
                city.getNameEn());
    }
}
