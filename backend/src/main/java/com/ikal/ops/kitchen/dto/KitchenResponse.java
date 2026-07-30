package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import java.util.UUID;

public record KitchenResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID outletId,
        String nameEn,
        String nameAr,
        KitchenType kitchenType,
        Integer capacityLevel,
        KitchenStatus status
) {

    public static KitchenResponse from(Kitchen kitchen) {
        return new KitchenResponse(
                kitchen.getId(),
                kitchen.getIkalCompanyId(),
                kitchen.getOutletId(),
                kitchen.getNameEn(),
                kitchen.getNameAr(),
                kitchen.getKitchenType(),
                kitchen.getCapacityLevel(),
                kitchen.getStatus());
    }
}
