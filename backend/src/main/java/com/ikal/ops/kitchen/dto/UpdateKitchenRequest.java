package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateKitchenRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotBlank String routingKey,
        @NotNull KitchenType kitchenType,
        Integer capacityLevel,
        KitchenStatus status,
        String statusReason
) {
    public UpdateKitchenCommand toCommand() {
        return new UpdateKitchenCommand(
                nameEn, nameAr, routingKey, kitchenType, capacityLevel, status, statusReason);
    }

    public UpdateKitchenRequest(String nameEn, String nameAr, KitchenType kitchenType,
            Integer capacityLevel, KitchenStatus status, String statusReason) {
        this(nameEn, nameAr, "GENERAL", kitchenType, capacityLevel, status, statusReason);
    }
}
