package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenStation;
import com.ikal.ops.kitchen.domain.KitchenStationStatus;
import java.util.UUID;

public record KitchenStationResponse(
        UUID id,
        UUID kitchenId,
        String nameEn,
        String nameAr,
        int sortOrder,
        KitchenStationStatus status,
        Long version
) {
    public static KitchenStationResponse from(KitchenStation station) {
        return new KitchenStationResponse(
                station.getId(),
                station.getKitchenId(),
                station.getNameEn(),
                station.getNameAr(),
                station.getSortOrder(),
                station.getStatus(),
                station.getVersion());
    }
}
