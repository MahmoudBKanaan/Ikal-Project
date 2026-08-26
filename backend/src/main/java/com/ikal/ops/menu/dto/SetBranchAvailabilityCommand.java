package com.ikal.ops.menu.dto;

import java.util.UUID;

public record SetBranchAvailabilityCommand(
        UUID menuItemId,
        UUID outletId,
        UUID kitchenId,
        boolean available,
        String unavailableReasonEn,
        String unavailableReasonAr) {
}
