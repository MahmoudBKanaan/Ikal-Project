package com.ikal.ops.customer.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateCustomerRatingRequest(
        UUID menuItemId,
        @NotNull @Min(1) @Max(5) Integer rating,
        @NoControlCharacters @CodePointLength(max = 4000) String comment) {

    public CreateCustomerRatingCommand toCommand(UUID orderId) {
        return new CreateCustomerRatingCommand(orderId, menuItemId, rating, comment);
    }
}
