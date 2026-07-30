package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderItemResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderModifierResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerOrderDetailService implements CustomerOrderDetailService {
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;
    private final OrderItemModifierRepository modifierRepository;

    public DefaultCustomerOrderDetailService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository) {
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(modifierRepository, "modifierRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerOrderDetailResponse getOrder(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(DefaultCustomerOrderDetailService::unavailable);
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(DefaultCustomerOrderDetailService::unavailable);

        List<CustomerOrderItemResponse> items = new ArrayList<>();
        itemRepository.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId)
                .forEach(item -> items.add(new CustomerOrderItemResponse(
                        item.getId(), item.getMenuItemId(), item.getItemNameSnapshotEn(),
                        item.getItemNameSnapshotAr(), item.getQuantity(), item.getUnitPrice(),
                        item.getTotalPrice(), item.getStatus(), modifierRepository
                                .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                                .stream().map(DefaultCustomerOrderDetailService::modifier).toList())));
        return new CustomerOrderDetailResponse(order.getId(), order.getBrandId(),
                order.getOutletId(), order.getSalesChannelId(), order.getOrderType(),
                order.getStatus(), order.getSubtotal(), order.getDiscountTotal(),
                order.getDeliveryFee(), order.getTaxTotal(), order.getGrandTotal(),
                order.getCurrency(), order.getCustomerNote(), order.getPlacedAt(),
                order.getCreatedAt(), items);
    }

    private static CustomerOrderModifierResponse modifier(OrderItemModifier value) {
        return new CustomerOrderModifierResponse(value.getId(), value.getModifierId(),
                value.getModifierNameSnapshotEn(), value.getModifierNameSnapshotAr(),
                value.getPriceDeltaSnapshot());
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
