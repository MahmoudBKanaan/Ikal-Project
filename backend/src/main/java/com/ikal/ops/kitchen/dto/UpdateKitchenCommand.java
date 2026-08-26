package com.ikal.ops.kitchen.dto;

import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;

public record UpdateKitchenCommand(
        String nameEn,
        String nameAr,
        String routingKey,
        KitchenType kitchenType,
        Integer capacityLevel,
        KitchenStatus status,
        String statusReason
) {
    public UpdateKitchenCommand(String nameEn, String nameAr, KitchenType kitchenType,
            Integer capacityLevel, KitchenStatus status, String statusReason) {
        this(nameEn, nameAr, "GENERAL", kitchenType, capacityLevel, status, statusReason);
    }
}
