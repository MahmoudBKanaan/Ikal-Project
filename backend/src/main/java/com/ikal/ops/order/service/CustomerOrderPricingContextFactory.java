package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerResolvedDeliveryFee;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Builds internal pricing policy exclusively from authenticated and server-configured values. */
@Component
public class CustomerOrderPricingContextFactory {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");
    private final BigDecimal deliveryFee;
    private final BigDecimal taxRate;
    private final boolean deliveryFeeTaxable;

    public CustomerOrderPricingContextFactory(
            @Value("${ikal.orders.delivery-fee:0}") BigDecimal deliveryFee,
            @Value("${ikal.orders.tax-rate:0}") BigDecimal taxRate,
            @Value("${ikal.orders.delivery-fee-taxable:false}") boolean deliveryFeeTaxable) {
        this.deliveryFee = Objects.requireNonNull(deliveryFee, "deliveryFee is required");
        this.taxRate = Objects.requireNonNull(taxRate, "taxRate is required");
        this.deliveryFeeTaxable = deliveryFeeTaxable;
    }

    public OrderPricingRequest create(CreateOrderCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        return new OrderPricingRequest(user.ikalCompanyId(), command, user,
                LocalDate.now(RIYADH), List.of(), new ServerResolvedDeliveryFee(deliveryFee),
                new ServerResolvedTaxRule(taxRate, deliveryFeeTaxable));
    }
}
