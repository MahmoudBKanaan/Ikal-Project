package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandDestination;
import com.ikal.ops.brand.domain.BrandDestinationStatus;
import com.ikal.ops.brand.domain.BrandDestinationType;
import java.util.UUID;

public record BrandDestinationResponse(
        UUID id,
        UUID brandId,
        BrandDestinationType destinationType,
        String url,
        String labelEn,
        String labelAr,
        int sortOrder,
        BrandDestinationStatus status,
        Long version
) {
    public static BrandDestinationResponse from(BrandDestination destination) {
        return new BrandDestinationResponse(
                destination.getId(),
                destination.getBrandId(),
                destination.getDestinationType(),
                destination.getUrl(),
                destination.getLabelEn(),
                destination.getLabelAr(),
                destination.getSortOrder(),
                destination.getStatus(),
                destination.getVersion());
    }
}
