package com.ikal.ops.customer.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record UpdateCustomerAddressRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 100) String label,
        @NotBlank @NoControlCharacters @CodePointLength(max = 120) String city,
        @NotBlank @NoControlCharacters @CodePointLength(max = 120) String district,
        @NotBlank @NoControlCharacters @CodePointLength(max = 500) String addressLine,
        @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {

    public UpdateCustomerAddressCommand toCommand() {
        return new UpdateCustomerAddressCommand(
                label, city, district, addressLine, latitude, longitude);
    }
}
