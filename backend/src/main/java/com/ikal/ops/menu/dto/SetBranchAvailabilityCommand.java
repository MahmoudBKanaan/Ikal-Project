package com.ikal.ops.menu.dto;

import java.util.UUID;

public record SetBranchAvailabilityCommand(
        UUID menuItemId,
        UUID outletId,
        boolean available,
        String unavailableReasonEn,
        String unavailableReasonAr) {
}
