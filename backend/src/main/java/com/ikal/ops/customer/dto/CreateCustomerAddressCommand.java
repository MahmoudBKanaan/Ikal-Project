package com.ikal.ops.customer.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateCustomerAddressCommand(
        String label,
        UUID cityId,
        UUID neighborhoodId,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude) {
}
