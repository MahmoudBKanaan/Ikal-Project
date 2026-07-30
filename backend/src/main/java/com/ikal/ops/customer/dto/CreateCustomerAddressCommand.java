package com.ikal.ops.customer.dto;

import java.math.BigDecimal;

public record CreateCustomerAddressCommand(
        String label,
        String city,
        String district,
        String addressLine,
        BigDecimal latitude,
        BigDecimal longitude) {
}
