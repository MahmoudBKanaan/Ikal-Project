package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateMenuItemPriceRequest(
        @NotNull @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4)
        @Schema(type = "string", pattern = "^(0|[1-9][0-9]*)(\\.[0-9]{1,4})?$",
                example = "39.0000") BigDecimal price,
        @NotNull @Pattern(regexp = "^[A-Z]{3}$") String currency,
        boolean taxIncluded,
        @NotNull LocalDate validFrom,
        LocalDate validTo,
        @NotNull Long version) {
    @AssertTrue(message = "validTo must not be before validFrom")
    public boolean isValidDateRange() {
        return validFrom == null || validTo == null || !validTo.isBefore(validFrom);
    }

    public UpdateMenuItemPriceCommand toCommand() {
        return new UpdateMenuItemPriceCommand(
                price, currency, taxIncluded, validFrom, validTo, version);
    }
}
