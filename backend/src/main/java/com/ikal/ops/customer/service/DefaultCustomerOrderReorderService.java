package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerReorderQuoteResponse;
import com.ikal.ops.customer.dto.CustomerReorderQuoteResponse.ReorderItemResponse;
import com.ikal.ops.customer.dto.CustomerReorderQuoteResponse.SpecificationSelectionResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.OrderPricingResult;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.CustomerOrderPricingContextFactory;
import com.ikal.ops.order.service.OrderPricingEngine;
import com.ikal.ops.security.CurrentUser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerOrderReorderService implements CustomerOrderReorderService {
    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final OrderItemModifierRepository modifiers;
    private final OrderItemSpecificationOptionRepository specificationOptions;
    private final CustomerOrderPricingContextFactory pricingContexts;
    private final OrderPricingEngine pricingEngine;

    public DefaultCustomerOrderReorderService(CustomerRepository customers, OrderRepository orders,
            OrderItemRepository items, OrderItemModifierRepository modifiers,
            OrderItemSpecificationOptionRepository specificationOptions,
            CustomerOrderPricingContextFactory pricingContexts, OrderPricingEngine pricingEngine) {
        this.customers = Objects.requireNonNull(customers);
        this.orders = Objects.requireNonNull(orders);
        this.items = Objects.requireNonNull(items);
        this.modifiers = Objects.requireNonNull(modifiers);
        this.specificationOptions = Objects.requireNonNull(specificationOptions);
        this.pricingContexts = Objects.requireNonNull(pricingContexts);
        this.pricingEngine = Objects.requireNonNull(pricingEngine);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerReorderQuoteResponse quote(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId);
        Objects.requireNonNull(user);
        Customer customer = customers.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(value -> value.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(DefaultCustomerOrderReorderService::unavailable);
        Order order = orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .filter(value -> value.belongsToCustomer(customer.getId()))
                .orElseThrow(DefaultCustomerOrderReorderService::unavailable);
        if (order.getOrderType() != OrderType.PICKUP && order.getOrderType() != OrderType.DELIVERY) {
            throw new IllegalArgumentException("order type cannot be reordered in the customer app");
        }

        List<ReorderItemResponse> responseItems = new ArrayList<>();
        List<CreateOrderItemCommand> commands = new ArrayList<>();
        items.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId).forEach(item -> {
            List<UUID> modifierIds = modifiers
                    .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                    .stream().map(value -> value.getModifierId()).toList();
            LinkedHashMap<UUID, List<UUID>> groupedOptions = new LinkedHashMap<>();
            specificationOptions
                    .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                    .forEach(value -> groupedOptions
                            .computeIfAbsent(value.getSpecificationId(), ignored -> new ArrayList<>())
                            .add(value.getOptionId()));
            List<SpecificationSelectionResponse> selections = groupedOptions.entrySet().stream()
                    .map(entry -> new SpecificationSelectionResponse(entry.getKey(), entry.getValue()))
                    .toList();
            List<UUID> optionIds = groupedOptions.values().stream().flatMap(List::stream).toList();
            commands.add(new CreateOrderItemCommand(item.getMenuItemId(), item.getQuantity(),
                    modifierIds, optionIds));
            responseItems.add(new ReorderItemResponse(item.getMenuItemId(), item.getQuantity(),
                    modifierIds, selections));
        });
        if (commands.isEmpty()) throw new IllegalArgumentException("order has no reorderable items");

        CreateOrderCommand command = new CreateOrderCommand(order.getBrandId(), order.getOutletId(),
                order.getSalesChannelId(), null, "reorder-quote:" + orderId, order.getOrderType(),
                order.getCustomerNote(), commands);
        OrderPricingResult pricing = pricingEngine.price(pricingContexts.create(command, user));
        return CustomerReorderQuoteResponse.from(order.getBrandId(), order.getOutletId(),
                order.getSalesChannelId(), order.getOrderType(), order.getCustomerNote(), pricing,
                responseItems);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
