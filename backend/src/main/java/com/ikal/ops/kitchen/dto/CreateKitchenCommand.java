package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenType;
import java.util.UUID;

public record CreateKitchenCommand(
        UUID ikalCompanyId,
        UUID outletId,
        String nameEn,
        String nameAr,
        KitchenType kitchenType,
        Integer capacityLevel
) {
}
