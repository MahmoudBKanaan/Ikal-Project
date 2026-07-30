package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.util.List;

public record ModifierValidationResult(
        List<ValidatedModifier> modifiers,
        BigDecimal totalPriceDelta) {

    public ModifierValidationResult {
        modifiers = List.copyOf(modifiers);
    }
}
