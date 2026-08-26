package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.dto.CreateCustomerOrderRequest;
import com.ikal.ops.customer.dto.CustomerOrderQuoteResponse;
import com.ikal.ops.customer.service.CustomerOrderQuoteAddressValidationService;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import com.ikal.ops.order.service.CustomerOrderPricingContextFactory;
import com.ikal.ops.order.service.OrderPricingEngine;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomerOrderQuoteControllerTest {
    @Test
    void returnsServerPricingEstimateAndAvailablePaymentMethods() {
        CustomerOrderPricingContextFactory pricingContexts =
                mock(CustomerOrderPricingContextFactory.class);
        OrderPricingEngine pricingEngine = mock(OrderPricingEngine.class);
        CustomerOrderQuoteAddressValidationService addressValidation =
                mock(CustomerOrderQuoteAddressValidationService.class);
        CustomerOrderQuoteController controller = new CustomerOrderQuoteController(
                pricingContexts, pricingEngine, addressValidation, 15, 10);
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        CreateCustomerOrderRequest request = new CreateCustomerOrderRequest(
                brandId, outletId, null, null, addressId, PaymentMethod.CASH,
                channelId, OrderType.DELIVERY,
                "MOBILE-quote-1", null,
                List.of(new CreateCustomerOrderRequest.CreateCustomerOrderItemRequest(
                        itemId, 2, List.of(), List.of())));
        OrderPricingRequest pricing = mock(OrderPricingRequest.class);
        when(pricingContexts.create(request.toOrderCommand(), user)).thenReturn(pricing);
        OrderPricingResult result = mock(OrderPricingResult.class);
        when(result.pricedItems()).thenReturn(List.of(new ServerPricedOrderItem(
                new BigDecimal("26.0000"), List.of(),
                List.of(new BigDecimal("2.0000")), 2)));
        when(result.subtotal()).thenReturn(new BigDecimal("56.0000"));
        when(result.discountTotal()).thenReturn(BigDecimal.ZERO);
        when(result.deliveryFee()).thenReturn(new BigDecimal("10.0000"));
        when(result.taxTotal()).thenReturn(new BigDecimal("9.9000"));
        when(result.grandTotal()).thenReturn(new BigDecimal("75.9000"));
        when(result.currency()).thenReturn("SAR");
        when(result.appliedOffers()).thenReturn(List.of());
        when(pricing.taxRule()).thenReturn(new ServerResolvedTaxRule(new BigDecimal("0.15"), true));
        when(pricingEngine.price(pricing)).thenReturn(result);

        CustomerOrderQuoteResponse response = controller.quote(user, request).data();

        assertThat(response.taxRate()).isEqualByComparingTo("0.15");
        assertThat(response.taxTotal()).isEqualByComparingTo("9.9000");
        assertThat(response.grandTotal()).isEqualByComparingTo("75.9000");
        assertThat(response.estimatedFulfillmentMinutes()).isEqualTo(15);
        assertThat(response.paymentMethods()).containsExactly(PaymentMethod.CASH);
        assertThat(response.lines()).singleElement().satisfies(line -> {
            assertThat(line.menuItemId()).isEqualTo(itemId);
            assertThat(line.unitPrice()).isEqualByComparingTo("28.0000");
            assertThat(line.totalPrice()).isEqualByComparingTo("56.0000");
        });
    }
}
