package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderItemResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderModifierResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderSpecificationResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.AppliedOfferResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

@Service
public class DefaultCustomerOrderDetailService implements CustomerOrderDetailService {
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;
    private final OrderItemModifierRepository modifierRepository;
    private final OrderItemSpecificationOptionRepository specificationRepository;
    private final OutletRepository outletRepository;
    private final JdbcTemplate jdbc;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultCustomerOrderDetailService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationRepository,
            OutletRepository outletRepository,
            JdbcTemplate jdbc) {
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(modifierRepository, "modifierRepository is required");
        this.specificationRepository = Objects.requireNonNull(
                specificationRepository, "specificationRepository is required");
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    public DefaultCustomerOrderDetailService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository) {
        this(customerRepository, orderRepository, itemRepository, modifierRepository,
                (OutletRepository) null);
    }

    public DefaultCustomerOrderDetailService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository, OutletRepository outletRepository) {
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(modifierRepository, "modifierRepository is required");
        this.specificationRepository = null;
        this.outletRepository = outletRepository;
        this.jdbc = null;
    }

    DefaultCustomerOrderDetailService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationRepository,
            OutletRepository outletRepository) {
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(modifierRepository, "modifierRepository is required");
        this.specificationRepository = Objects.requireNonNull(
                specificationRepository, "specificationRepository is required");
        this.outletRepository = outletRepository;
        this.jdbc = null;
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
                                .stream().map(DefaultCustomerOrderDetailService::modifier).toList(),
                        specificationRepository == null ? List.of() : specificationRepository
                                .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                                .stream().map(DefaultCustomerOrderDetailService::specification).toList())));
        List<AppliedOfferResponse> appliedOffers = jdbc == null ? List.of() : jdbc.query("""
                SELECT offer_id, offer_code, title_en, title_ar, discount_amount,
                       explanation_en, explanation_ar
                FROM order_offer_snapshots WHERE order_id = ? ORDER BY priority, id
                """, (result, row) -> new AppliedOfferResponse(
                        result.getObject("offer_id", UUID.class), result.getString("offer_code"),
                        result.getString("title_en"), result.getString("title_ar"),
                        result.getBigDecimal("discount_amount"),
                        result.getString("explanation_en"), result.getString("explanation_ar")),
                orderId);
        Outlet outlet = order.getOutletId() == null || outletRepository == null
                ? null
                : outletRepository.findAccessibleById(order.getOutletId()).orElse(null);
        return new CustomerOrderDetailResponse(order.getId(), order.getOrderNumber(),
                order.getBrandId(),
                order.getOutletId(),
                outlet == null ? null : outlet.getNameEn(),
                outlet == null ? null : outlet.getNameAr(),
                outlet == null ? null : outlet.getLatitude(),
                outlet == null ? null : outlet.getLongitude(),
                order.getSalesChannelId(), order.getOrderType(),
                order.getStatus(), order.getSubtotal(), order.getDiscountTotal(),
                order.getDeliveryFee(), order.getTaxTotal(), order.getGrandTotal(),
                order.getCurrency(), order.getCustomerNote(), order.getDeliveryAddressLabel(),
                order.getDeliveryCity(), order.getDeliveryDistrict(),
                order.getDeliveryCityId(), order.getDeliveryNeighborhoodId(),
                order.getDeliveryCityNameAr(), order.getDeliveryDistrictNameAr(),
                order.getDeliveryAddressLine(), order.getPlacedAt(), order.getCreatedAt(),
                items, appliedOffers);
    }

    private static CustomerOrderModifierResponse modifier(OrderItemModifier value) {
        return new CustomerOrderModifierResponse(value.getId(), value.getModifierId(),
                value.getModifierNameSnapshotEn(), value.getModifierNameSnapshotAr(),
                value.getPriceDeltaSnapshot());
    }

    private static CustomerOrderSpecificationResponse specification(
            OrderItemSpecificationOption value) {
        return new CustomerOrderSpecificationResponse(
                value.getId(), value.getSpecificationId(), value.getOptionId(),
                value.getSpecificationNameSnapshotEn(), value.getSpecificationNameSnapshotAr(),
                value.getOptionNameSnapshotEn(), value.getOptionNameSnapshotAr(),
                value.getPriceDeltaSnapshot());
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
