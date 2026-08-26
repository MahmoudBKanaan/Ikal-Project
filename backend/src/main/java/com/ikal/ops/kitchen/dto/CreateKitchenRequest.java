package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateKitchenRequest(
        @NotNull UUID ikalCompanyId,
        @NotNull UUID outletId,
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotBlank String routingKey,
        @NotNull KitchenType kitchenType,
        Integer capacityLevel
) {

    public CreateKitchenCommand toCommand() {
        return new CreateKitchenCommand(
                ikalCompanyId, outletId, nameEn, nameAr, routingKey, kitchenType, capacityLevel);
    }

    public CreateKitchenRequest(UUID ikalCompanyId, UUID outletId, String nameEn, String nameAr,
            KitchenType kitchenType, Integer capacityLevel) {
        this(ikalCompanyId, outletId, nameEn, nameAr, "GENERAL", kitchenType, capacityLevel);
    }
}
