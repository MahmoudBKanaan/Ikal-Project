package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.order.domain.GuestOrderCustomerData;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateGuestOrderCommand;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.CreatePricedOrderRequest;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultGuestOrderCreationServiceTest {
    @Mock private OrderCreationService orderCreationService;
    @Mock private OrderIssuingLegalEntityResolver legalEntityResolver;
    @Mock private Order createdOrder;

    @Test
    void delegatesToAuthoritativeCreatorWithNullCustomerIdAndGuestSnapshot() {
        GuestOrderCreationService service =
                new DefaultGuestOrderCreationService(orderCreationService, legalEntityResolver);
        UUID legalEntityId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        OrderPricingRequest pricing = pricingRequest();
        GuestOrderCustomerData guest = new GuestOrderCustomerData(
                "Visitor", "+966500000002", null);
        CreateGuestOrderCommand command = new CreateGuestOrderCommand(
                pricing, UUID.randomUUID(), kitchenId, guest);
        when(legalEntityResolver.resolve(pricing.ikalCompanyId(), pricing.command().brandId(),
                pricing.command().outletId())).thenReturn(legalEntityId);
        when(orderCreationService.create(org.mockito.ArgumentMatchers.any()))
                .thenReturn(createdOrder);

        assertThat(service.createGuestOrder(command)).isSameAs(createdOrder);

        ArgumentCaptor<CreatePricedOrderRequest> captor =
                ArgumentCaptor.forClass(CreatePricedOrderRequest.class);
        verify(orderCreationService).create(captor.capture());
        assertThat(captor.getValue().customerId()).isNull();
        assertThat(captor.getValue().guestCustomerData()).isSameAs(guest);
        assertThat(captor.getValue().legalEntityId()).isEqualTo(legalEntityId);
        assertThat(captor.getValue().kitchenId()).isEqualTo(kitchenId);
    }

    @Test
    void requiresGuestContactAndRejectsAccountGuestCombination() {
        assertThatThrownBy(() -> new CreateGuestOrderCommand(
                pricingRequest(), null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("guestCustomerData is required");
        assertThatThrownBy(() -> new CreatePricedOrderRequest(
                pricingRequest(), null, null, UUID.randomUUID(),
                new GuestOrderCustomerData("Guest", "+966500000003", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("customerId and guestCustomerData are mutually exclusive");
    }

    private static OrderPricingRequest pricingRequest() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "guest-order",
                Set.of("menu.read"), Set.of());
        CreateOrderCommand command = new CreateOrderCommand(
                UUID.randomUUID(), null, UUID.randomUUID(), null,
                "GUEST-" + UUID.randomUUID(), OrderType.PICKUP, null,
                List.of(new CreateOrderItemCommand(
                        UUID.randomUUID(), 1, List.of(), List.of())));
        return new OrderPricingRequest(companyId, command, user, LocalDate.of(2026, 7, 14),
                List.of(), null, new ServerResolvedTaxRule(BigDecimal.ZERO, false));
    }
}
