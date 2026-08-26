package com.ikal.ops.order.service;

import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/** Deterministic offer-amount math shared by quote, order creation, and tests. */
final class OfferDiscountCalculator {
    private OfferDiscountCalculator() {}

    static BigDecimal calculate(
            String type,
            BigDecimal value,
            List<UUID> menuItemIds,
            List<CreateOrderItemCommand> commands,
            List<ServerPricedOrderItem> priced,
            BigDecimal remaining) {
        return switch (type) {
            case "PERCENTAGE" -> MoneyValues.normalize(eligibleSubtotal(menuItemIds, commands, priced)
                    .multiply(value).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
            case "FIXED_AMOUNT" -> fixedAmount(value, menuItemIds, commands, priced, remaining);
            case "FIXED_ITEM_PRICE" -> fixedItemPrice(value, menuItemIds, commands, priced);
            default -> throw new IllegalStateException("Unsupported offer discount type");
        };
    }

    static BigDecimal lineTotal(ServerPricedOrderItem item) {
        BigDecimal unit = item.baseUnitPrice();
        for (BigDecimal delta : item.modifierPriceDeltas()) unit = unit.add(delta);
        for (BigDecimal delta : item.specificationPriceDeltas()) unit = unit.add(delta);
        return MoneyValues.normalize(unit.multiply(BigDecimal.valueOf(item.quantity())));
    }

    private static BigDecimal fixedAmount(
            BigDecimal value,
            List<UUID> menuItemIds,
            List<CreateOrderItemCommand> commands,
            List<ServerPricedOrderItem> priced,
            BigDecimal remaining) {
        BigDecimal cap = menuItemIds.isEmpty()
                ? remaining
                : eligibleSubtotal(menuItemIds, commands, priced);
        if (cap.signum() <= 0) return MoneyValues.zero();
        return MoneyValues.normalize(value.min(cap));
    }

    private static BigDecimal eligibleSubtotal(
            List<UUID> menuItemIds,
            List<CreateOrderItemCommand> commands,
            List<ServerPricedOrderItem> priced) {
        BigDecimal total = BigDecimal.ZERO;
        for (int index = 0; index < commands.size(); index++) {
            if (!menuItemIds.isEmpty() && !menuItemIds.contains(commands.get(index).menuItemId())) continue;
            total = total.add(lineTotal(priced.get(index)));
        }
        return MoneyValues.normalize(total);
    }

    private static BigDecimal fixedItemPrice(
            BigDecimal value,
            List<UUID> menuItemIds,
            List<CreateOrderItemCommand> commands,
            List<ServerPricedOrderItem> priced) {
        if (menuItemIds.isEmpty()) return MoneyValues.zero();
        BigDecimal discount = BigDecimal.ZERO;
        for (int index = 0; index < commands.size(); index++) {
            if (!menuItemIds.contains(commands.get(index).menuItemId())) continue;
            ServerPricedOrderItem item = priced.get(index);
            BigDecimal offered = value.multiply(BigDecimal.valueOf(item.quantity()));
            discount = discount.add(lineTotal(item).subtract(offered).max(BigDecimal.ZERO));
        }
        return MoneyValues.normalize(discount);
    }
}
