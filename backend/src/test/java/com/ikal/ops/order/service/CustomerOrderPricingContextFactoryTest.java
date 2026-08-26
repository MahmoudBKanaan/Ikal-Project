package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerOrderPricingContextFactoryTest {
    @Test
    void createsPricingContextFromServerPolicyAndAuthenticatedTenant() {
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        CreateOrderCommand command = new CreateOrderCommand(UUID.randomUUID(), null,
                UUID.randomUUID(), null, "app-123", OrderType.DELIVERY, null,
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 1, List.of(), List.of())));

        OrderPricingRequest result = new CustomerOrderPricingContextFactory(
                new BigDecimal("8.0000"), new BigDecimal("0.15"), true)
                .create(command, user);

        assertThat(result.ikalCompanyId()).isEqualTo(user.ikalCompanyId());
        assertThat(result.user()).isNotSameAs(user);
        assertThat(result.user().userId()).isEqualTo(user.userId());
        assertThat(result.user().ikalCompanyId()).isEqualTo(user.ikalCompanyId());
        assertThat(result.user().subject()).isEqualTo(user.subject());
        assertThat(result.user().hasPermission("menu.read")).isTrue();
        assertThat(result.user().hasScope(ScopeType.BRAND, command.brandId())).isTrue();
        assertThat(user.hasPermission("menu.read")).isFalse();
        assertThat(user.hasScope(ScopeType.BRAND, command.brandId())).isFalse();
        assertThat(result.command()).isSameAs(command);
        assertThat(result.discounts()).isEmpty();
        assertThat(result.deliveryFee().amount()).isEqualByComparingTo("8.0000");
        assertThat(result.taxRule().rate()).isEqualByComparingTo("0.15");
        assertThat(result.taxRule().deliveryFeeTaxable()).isTrue();
    }

    @Test
    void rejectsAnyCustomerOrderVatRateOtherThanSaudiFifteenPercent() {
        assertThatThrownBy(() -> new CustomerOrderPricingContextFactory(
                BigDecimal.ZERO, BigDecimal.ZERO, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("customer order VAT rate must be 0.15");
        assertThatThrownBy(() -> new CustomerOrderPricingContextFactory(
                BigDecimal.ZERO, new BigDecimal("0.05"), true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("customer order VAT rate must be 0.15");
    }
}
