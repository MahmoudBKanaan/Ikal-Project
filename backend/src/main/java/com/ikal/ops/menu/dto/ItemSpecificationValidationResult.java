package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.util.List;

public record ItemSpecificationValidationResult(
        List<ValidatedSpecificationOption> options,
        BigDecimal totalPriceDelta) {

    public ItemSpecificationValidationResult {
        options = List.copyOf(options);
    }
}
