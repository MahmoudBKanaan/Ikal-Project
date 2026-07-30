package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import java.util.UUID;

public record KitchenSearchQuery(
        UUID ikalCompanyId,
        UUID outletId,
        KitchenType kitchenType,
        KitchenStatus status,
        String query
) {
}
