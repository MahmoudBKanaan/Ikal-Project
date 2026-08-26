package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record SetBranchAvailabilityRequest(
        @NotNull UUID outletId,
        UUID kitchenId,
        boolean available,
        @Size(max = 500) String unavailableReasonEn,
        @Size(max = 500) String unavailableReasonAr) {

    @AssertTrue(message = "English and Arabic reasons are required when unavailable")
    public boolean isValidUnavailableReason() {
        return available
                || (StringUtils.hasText(unavailableReasonEn)
                        && StringUtils.hasText(unavailableReasonAr));
    }

    @AssertTrue(message = "kitchenId is required when available and omitted when unavailable")
    public boolean isValidKitchenSelection() {
        return available == (kitchenId != null);
    }

    public SetBranchAvailabilityCommand toCommand(UUID menuItemId) {
        return new SetBranchAvailabilityCommand(
                menuItemId,
                outletId,
                kitchenId,
                available,
                unavailableReasonEn,
                unavailableReasonAr);
    }
}
