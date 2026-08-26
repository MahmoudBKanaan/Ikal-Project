package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.payment.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Cashier input contains selections only; all monetary values are server resolved. */
public record CreateCashierOrderRequest(
        @NotNull UUID brandId,
        @NotNull UUID outletId,
        @NotNull OrderType orderType,
        @NotNull PaymentMethod paymentMethod,
        @Size(max = 255) String customerName,
        @Size(max = 50) String customerPhone,
        @Email @Size(max = 255) String customerEmail,
        @Size(max = 1000) String customerNote,
        @NotEmpty List<@Valid Item> items) {

    public record Item(
            @NotNull UUID menuItemId,
            @Min(1) @Max(99) int quantity,
            List<@NotNull UUID> modifierIds,
            List<@NotNull UUID> specificationOptionIds) {
    }
}
