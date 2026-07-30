package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.security.CurrentUser;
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
        assertThat(result.user()).isSameAs(user);
        assertThat(result.command()).isSameAs(command);
        assertThat(result.discounts()).isEmpty();
        assertThat(result.deliveryFee().amount()).isEqualByComparingTo("8.0000");
        assertThat(result.taxRule().rate()).isEqualByComparingTo("0.15");
        assertThat(result.taxRule().deliveryFeeTaxable()).isTrue();
    }
}
