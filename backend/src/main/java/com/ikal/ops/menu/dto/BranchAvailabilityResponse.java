package com.ikal.ops.menu.dto;

import java.time.Instant;
import java.util.UUID;

public record BranchAvailabilityResponse(
        UUID id,
        UUID menuItemId,
        UUID outletId,
        boolean available,
        String unavailableReasonEn,
        String unavailableReasonAr,
        Instant updatedAt) {
}
