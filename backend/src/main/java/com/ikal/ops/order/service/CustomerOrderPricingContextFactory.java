package com.ikal.ops.order.service;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerResolvedDeliveryFee;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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
            @Value("${ikal.orders.tax-rate:0.15}") BigDecimal taxRate,
            @Value("${ikal.orders.delivery-fee-taxable:true}") boolean deliveryFeeTaxable) {
        this.deliveryFee = Objects.requireNonNull(deliveryFee, "deliveryFee is required");
        this.taxRate = requireSaudiVatRate(taxRate);
        this.deliveryFeeTaxable = deliveryFeeTaxable;
    }

    private static BigDecimal requireSaudiVatRate(BigDecimal taxRate) {
        Objects.requireNonNull(taxRate, "taxRate is required");
        if (taxRate.compareTo(ServerResolvedTaxRule.SAUDI_VAT_RATE) != 0) {
            throw new IllegalArgumentException("customer order VAT rate must be 0.15");
        }
        return taxRate;
    }

    public OrderPricingRequest create(CreateOrderCommand command, CurrentUser user) {
        return create(command, user, null);
    }

    public OrderPricingRequest create(
            CreateOrderCommand command, CurrentUser user, String requestedOfferCode) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        return new OrderPricingRequest(user.ikalCompanyId(), command, pricingUser(command, user),
                LocalDate.now(RIYADH), List.of(), new ServerResolvedDeliveryFee(deliveryFee),
                new ServerResolvedTaxRule(taxRate, deliveryFeeTaxable), requestedOfferCode);
    }

    private CurrentUser pricingUser(CreateOrderCommand command, CurrentUser user) {
        // Menu validation services also serve management endpoints and therefore
        // require menu.read. A customer quote/order is already constrained by the
        // authenticated tenant and requested brand, so grant that one capability
        // only to this request-local pricing context. The authenticated principal
        // and its persistent roles/scopes are never mutated.
        Set<String> permissions = new HashSet<>(user.permissions());
        permissions.add("menu.read");
        Set<ResolvedScope> scopes = new HashSet<>(user.scopes());
        scopes.add(ResolvedScope.of(ScopeType.BRAND, command.brandId()));
        return new CurrentUser(user.userId(), user.ikalCompanyId(), user.subject(), permissions, scopes);
    }
}
