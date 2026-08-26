package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerReorderQuoteResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderPricingRequest;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.CustomerOrderPricingContextFactory;
import com.ikal.ops.order.service.OrderPricingEngine;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DefaultCustomerOrderReorderServiceTest {
    @Test
    void reconstructsSelectionsAndRequiresFreshServerPricing() {
        CustomerRepository customers = mock(CustomerRepository.class);
        OrderRepository orders = mock(OrderRepository.class);
        OrderItemRepository items = mock(OrderItemRepository.class);
        OrderItemModifierRepository modifiers = mock(OrderItemModifierRepository.class);
        OrderItemSpecificationOptionRepository options =
                mock(OrderItemSpecificationOptionRepository.class);
        CustomerOrderPricingContextFactory contexts = mock(CustomerOrderPricingContextFactory.class);
        OrderPricingEngine engine = mock(OrderPricingEngine.class);
        DefaultCustomerOrderReorderService service = new DefaultCustomerOrderReorderService(
                customers, orders, items, modifiers, options, contexts, engine);

        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        UUID modifierId = UUID.randomUUID();
        UUID specificationId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "customer", Set.of(), Set.of());
        Customer customer = mock(Customer.class);
        Order order = mock(Order.class);
        OrderItem item = mock(OrderItem.class);
        OrderItemModifier modifier = mock(OrderItemModifier.class);
        OrderItemSpecificationOption option = mock(OrderItemSpecificationOption.class);
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId())).thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(companyId);
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId)).thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
        when(order.getOrderType()).thenReturn(OrderType.DELIVERY);
        when(order.getBrandId()).thenReturn(brandId);
        when(order.getOutletId()).thenReturn(outletId);
        when(order.getSalesChannelId()).thenReturn(channelId);
        when(items.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId)).thenReturn(List.of(item));
        when(item.getId()).thenReturn(itemId);
        when(item.getMenuItemId()).thenReturn(menuItemId);
        when(item.getQuantity()).thenReturn(2);
        when(modifiers.findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(itemId)).thenReturn(List.of(modifier));
        when(modifier.getModifierId()).thenReturn(modifierId);
        when(options.findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(itemId)).thenReturn(List.of(option));
        when(option.getSpecificationId()).thenReturn(specificationId);
        when(option.getOptionId()).thenReturn(optionId);
        OrderPricingRequest request = mock(OrderPricingRequest.class);
        when(contexts.create(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(user))).thenReturn(request);
        OrderPricingResult pricing = mock(OrderPricingResult.class);
        when(pricing.subtotal()).thenReturn(new BigDecimal("40.0000"));
        when(pricing.grandTotal()).thenReturn(new BigDecimal("50.0000"));
        when(pricing.currency()).thenReturn("SAR");
        when(engine.price(request)).thenReturn(pricing);

        CustomerReorderQuoteResponse response = service.quote(orderId, user);

        assertThat(response.grandTotal()).isEqualByComparingTo("50.0000");
        assertThat(response.items()).singleElement().satisfies(line -> {
            assertThat(line.modifierIds()).containsExactly(modifierId);
            assertThat(line.selections()).singleElement().satisfies(selection -> {
                assertThat(selection.specificationId()).isEqualTo(specificationId);
                assertThat(selection.optionIds()).containsExactly(optionId);
            });
        });
    }
}
