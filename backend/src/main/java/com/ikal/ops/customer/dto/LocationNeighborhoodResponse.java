package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.SaudiNeighborhood;
import java.util.UUID;

public record LocationNeighborhoodResponse(
        UUID id,
        UUID cityId,
        String officialCode,
        String name,
        String nameAr,
        String nameEn) {

    public static LocationNeighborhoodResponse from(SaudiNeighborhood neighborhood, String locale) {
        return new LocationNeighborhoodResponse(
                neighborhood.getId(),
                neighborhood.getCityId(),
                neighborhood.getOfficialCode(),
                neighborhood.localizedName(locale),
                neighborhood.getNameAr(),
                neighborhood.getNameEn());
    }
}
