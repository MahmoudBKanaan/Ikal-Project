package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record KitchenSearchRequest(
        @NotNull UUID ikalCompanyId,
        UUID outletId,
        KitchenType kitchenType,
        KitchenStatus status,
        String query
) {
}
