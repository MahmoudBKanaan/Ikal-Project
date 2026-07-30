package com.ikal.ops.order.dto;

import com.ikal.ops.common.money.MoneyValues;
import java.math.BigDecimal;
import java.util.List;

/** Server-resolved prices for one requested order line; never populated from client totals. */
public record ServerPricedOrderItem(
        BigDecimal baseUnitPrice,
        List<BigDecimal> modifierPriceDeltas,
        List<BigDecimal> specificationPriceDeltas,
        int quantity) {

    public ServerPricedOrderItem {
        baseUnitPrice = MoneyValues.requireNonNegative(baseUnitPrice);
        modifierPriceDeltas = immutableValidatedDeltas(modifierPriceDeltas);
        specificationPriceDeltas = immutableValidatedDeltas(specificationPriceDeltas);
        if (quantity < 1 || quantity > 999) {
            throw new IllegalArgumentException("quantity is invalid");
        }
    }

    private static List<BigDecimal> immutableValidatedDeltas(List<BigDecimal> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream().map(MoneyValues::requireSigned).toList();
    }
}
