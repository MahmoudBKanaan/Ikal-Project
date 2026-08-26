package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.AppliedOffer;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.List;

/** Resolves currently eligible offers from server-owned campaign data. */
public interface OfferPricingService {
    List<AppliedOffer> evaluate(
            OrderPricingRequest request, List<ServerPricedOrderItem> items, BigDecimal subtotal);

    OfferPricingService NONE = (request, items, subtotal) -> List.of();
}
