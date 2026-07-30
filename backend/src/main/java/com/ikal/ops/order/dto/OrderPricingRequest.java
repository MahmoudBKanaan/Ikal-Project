package com.ikal.ops.order.dto;

import com.ikal.ops.security.CurrentUser;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Internal-only pricing context; no client-calculated price or total is accepted. */
public record OrderPricingRequest(
        UUID ikalCompanyId,
        CreateOrderCommand command,
        CurrentUser user,
        LocalDate effectiveDate,
        List<ServerValidatedDiscount> discounts,
        ServerResolvedDeliveryFee deliveryFee,
        ServerResolvedTaxRule taxRule) {
    public OrderPricingRequest {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        Objects.requireNonNull(effectiveDate, "effectiveDate is required");
        discounts = discounts == null ? List.of() : List.copyOf(discounts);
        if (discounts.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("discounts contain null values");
        }
        Objects.requireNonNull(taxRule, "taxRule is required");
    }
}
