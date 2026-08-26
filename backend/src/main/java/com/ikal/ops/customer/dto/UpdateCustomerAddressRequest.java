package com.ikal.ops.customer.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record UpdateCustomerAddressRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 100) String label,
        @NotNull UUID cityId,
        @NotNull UUID neighborhoodId,
        @NotBlank @NoControlCharacters @CodePointLength(max = 500) String addressLine,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {

    public UpdateCustomerAddressCommand toCommand() {
        return new UpdateCustomerAddressCommand(
                label, cityId, neighborhoodId, addressLine, latitude, longitude);
    }
}
