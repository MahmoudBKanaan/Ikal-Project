package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** SKB pricing rule: subtotal is the sum of server-priced item units and selected deltas. */
@Service
public class DefaultOrderSubtotalCalculator implements OrderSubtotalCalculator {
    @Override
    public BigDecimal calculate(List<ServerPricedOrderItem> items) {
        Objects.requireNonNull(items, "items are required");
        if (items.isEmpty()) {
            throw new IllegalArgumentException("items are required");
        }

        BigDecimal subtotal = MoneyValues.zero();
        for (ServerPricedOrderItem item : items) {
            Objects.requireNonNull(item, "item is required");
            BigDecimal unitPrice = item.baseUnitPrice();
            for (BigDecimal delta : item.modifierPriceDeltas()) {
                unitPrice = unitPrice.add(delta);
            }
            for (BigDecimal delta : item.specificationPriceDeltas()) {
                unitPrice = unitPrice.add(delta);
            }
            if (unitPrice.signum() < 0) {
                throw new IllegalArgumentException("resolved unit price must not be negative");
            }
            MoneyValues.requireFitsNumeric19_4(unitPrice);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.quantity()));
            MoneyValues.requireFitsNumeric19_4(lineTotal);
            subtotal = subtotal.add(lineTotal);
            MoneyValues.requireFitsNumeric19_4(subtotal);
        }
        return MoneyValues.requireNonNegative(subtotal);
    }
}
