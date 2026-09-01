package com.ikal.ops.order.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.dto.ManagementOrderItemDetail;
import com.ikal.ops.order.dto.ManagementOrderItemModifierDetail;
import com.ikal.ops.order.dto.ManagementOrderItemSpecificationDetail;
import com.ikal.ops.order.dto.ManagementOrderOfferSnapshot;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultManagementOrderDetailService implements ManagementOrderDetailService {
    private static final String ORDER_READ = "orders.order.read";

    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;
    private final OrderItemModifierRepository modifierRepository;
    private final OrderItemSpecificationOptionRepository specificationRepository;
    private final PermissionService permissionService;
    private final JdbcTemplate jdbc;
    private final LegalEntityRepository legalEntityRepository;
    private final BrandRepository brandRepository;
    private final OutletRepository outletRepository;
    private final KitchenRepository kitchenRepository;
    private final SalesChannelRepository salesChannelRepository;
    private final PaymentRepository paymentRepository;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultManagementOrderDetailService(OrderRepository orderRepository,
            OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationRepository,
            PermissionService permissionService,
            LegalEntityRepository legalEntityRepository,
            BrandRepository brandRepository,
            OutletRepository outletRepository,
            KitchenRepository kitchenRepository,
            SalesChannelRepository salesChannelRepository,
            PaymentRepository paymentRepository,
            JdbcTemplate jdbc) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(
                modifierRepository, "modifierRepository is required");
        this.specificationRepository = Objects.requireNonNull(
                specificationRepository, "specificationRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.legalEntityRepository = Objects.requireNonNull(
                legalEntityRepository, "legalEntityRepository is required");
        this.brandRepository = Objects.requireNonNull(
                brandRepository, "brandRepository is required");
        this.outletRepository = Objects.requireNonNull(
                outletRepository, "outletRepository is required");
        this.kitchenRepository = Objects.requireNonNull(
                kitchenRepository, "kitchenRepository is required");
        this.salesChannelRepository = Objects.requireNonNull(
                salesChannelRepository, "salesChannelRepository is required");
        this.paymentRepository = Objects.requireNonNull(
                paymentRepository, "paymentRepository is required");
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    public DefaultManagementOrderDetailService(OrderRepository orderRepository,
            OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            PermissionService permissionService) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(
                modifierRepository, "modifierRepository is required");
        this.specificationRepository = null;
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.legalEntityRepository = null;
        this.brandRepository = null;
        this.outletRepository = null;
        this.kitchenRepository = null;
        this.salesChannelRepository = null;
        this.paymentRepository = null;
        this.jdbc = null;
    }

    DefaultManagementOrderDetailService(OrderRepository orderRepository,
            OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationRepository,
            PermissionService permissionService,
            LegalEntityRepository legalEntityRepository,
            BrandRepository brandRepository,
            OutletRepository outletRepository,
            KitchenRepository kitchenRepository,
            SalesChannelRepository salesChannelRepository) {
        this(orderRepository, itemRepository, modifierRepository, specificationRepository,
                permissionService, legalEntityRepository, brandRepository, outletRepository,
                kitchenRepository, salesChannelRepository, null);
    }

    DefaultManagementOrderDetailService(OrderRepository orderRepository,
            OrderItemRepository itemRepository,
            OrderItemModifierRepository modifierRepository,
            OrderItemSpecificationOptionRepository specificationRepository,
            PermissionService permissionService,
            LegalEntityRepository legalEntityRepository,
            BrandRepository brandRepository,
            OutletRepository outletRepository,
            KitchenRepository kitchenRepository,
            SalesChannelRepository salesChannelRepository,
            PaymentRepository paymentRepository) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.itemRepository = Objects.requireNonNull(itemRepository, "itemRepository is required");
        this.modifierRepository = Objects.requireNonNull(
                modifierRepository, "modifierRepository is required");
        this.specificationRepository = Objects.requireNonNull(
                specificationRepository, "specificationRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.legalEntityRepository = legalEntityRepository;
        this.brandRepository = brandRepository;
        this.outletRepository = outletRepository;
        this.kitchenRepository = kitchenRepository;
        this.salesChannelRepository = salesChannelRepository;
        this.paymentRepository = paymentRepository;
        this.jdbc = null;
    }

    @Override
    @Transactional(readOnly = true)
    public ManagementOrderDetail getOrder(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultManagementOrderDetailService::unavailable);
        authorize(order, user);

        List<OrderItem> storedItems = itemRepository
                .findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId);
        LegalEntity legalEntity = legalEntityRepository == null ? null
                : legalEntityRepository.findById(order.getLegalEntityId()).orElse(null);
        Brand brand = brandRepository == null ? null
                : brandRepository.findById(order.getBrandId()).orElse(null);
        Outlet outlet = outletRepository == null ? null
                : outletRepository.findById(order.getOutletId()).orElse(null);
        SalesChannel salesChannel = salesChannelRepository == null ? null
                : salesChannelRepository.findById(order.getSalesChannelId()).orElse(null);
        Payment payment = paymentRepository == null ? null : paymentRepository
                .findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        orderId, user.ikalCompanyId())
                .orElse(null);
        Map<UUID, Kitchen> kitchens = kitchenDirectory(order, storedItems);
        BigDecimal subtotal = order.getSubtotal() == null ? BigDecimal.ZERO : order.getSubtotal();
        BigDecimal taxTotal = order.getTaxTotal() == null ? BigDecimal.ZERO : order.getTaxTotal();
        BigDecimal discountTotal = order.getDiscountTotal() == null
                ? BigDecimal.ZERO : order.getDiscountTotal();
        List<ManagementOrderItemDetail> items = new ArrayList<>();
        for (OrderItem item : storedItems) {
            List<ManagementOrderItemModifierDetail> modifiers = modifierRepository
                    .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                    .stream().map(DefaultManagementOrderDetailService::modifierDetail).toList();
            List<ManagementOrderItemSpecificationDetail> specifications =
                    specificationRepository == null ? List.of() : specificationRepository
                            .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(item.getId())
                            .stream().map(DefaultManagementOrderDetailService::specificationDetail).toList();
            Kitchen itemKitchen = kitchens.get(item.getKitchenId());
            items.add(new ManagementOrderItemDetail(item.getId(), item.getMenuItemId(),
                    item.getKitchenId(), nameEn(itemKitchen), nameAr(itemKitchen),
                    item.getProductId(), item.getItemNameSnapshotEn(),
                    item.getItemNameSnapshotAr(), item.getQuantity(), item.getUnitPrice(),
                    item.getTotalPrice(),
                    share(item.getTotalPrice(), subtotal, taxTotal),
                    share(item.getTotalPrice(), subtotal, discountTotal),
                    item.getStatus(), modifiers, specifications));
        }
        Kitchen orderKitchen = kitchens.get(order.getKitchenId());
        return new ManagementOrderDetail(order.getId(), order.getOrderNumber(),
                order.getLegalEntityId(),
                legalEntity == null ? unavailableEn() : legalEntity.getLegalNameEn(),
                legalEntity == null ? unavailableAr() : legalEntity.getLegalNameAr(),
                order.getBrandId(),
                brand == null ? unavailableEn() : brand.getNameEn(),
                brand == null ? unavailableAr() : brand.getNameAr(),
                order.getOutletId(),
                outlet == null ? unavailableEn() : outlet.getNameEn(),
                outlet == null ? unavailableAr() : outlet.getNameAr(),
                order.getKitchenId(), nameEn(orderKitchen), nameAr(orderKitchen),
                order.getCustomerId(), order.getSalesChannelId(),
                salesChannel == null ? unavailableEn() : salesChannel.getNameEn(),
                salesChannel == null ? unavailableAr() : salesChannel.getNameAr(),
                order.getOrderType(),
                order.getStatus(),
                payment == null ? null : payment.getMethod(),
                payment == null ? null : payment.getStatus(),
                order.getSubtotal(), order.getDiscountTotal(),
                order.getDeliveryFee(), order.getTaxTotal(), order.getGrandTotal(),
                order.getCurrency(), order.getCustomerNote(), order.getDeliveryAddressLabel(),
                order.getDeliveryCity(), order.getDeliveryDistrict(),
                order.getDeliveryCityId(), order.getDeliveryNeighborhoodId(),
                order.getDeliveryCityNameAr(), order.getDeliveryDistrictNameAr(),
                order.getDeliveryAddressLine(), order.getDeliveryLatitude(),
                order.getDeliveryLongitude(), order.getPlacedAt(), order.getCreatedAt(), items,
                loadOffers(orderId),
                order.getVersion(),
                OrderAllowedActions.forOrder(order));
    }

    private Map<UUID, Kitchen> kitchenDirectory(Order order, List<OrderItem> items) {
        if (kitchenRepository == null) return Map.of();
        List<UUID> ids = java.util.stream.Stream.concat(
                        java.util.stream.Stream.of(order.getKitchenId()),
                        items.stream().map(OrderItem::getKitchenId))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return kitchenRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Kitchen::getId, Function.identity()));
    }

    private static String nameEn(Kitchen kitchen) {
        return kitchen == null ? unavailableEn() : kitchen.getNameEn();
    }

    private static String nameAr(Kitchen kitchen) {
        return kitchen == null ? unavailableAr() : kitchen.getNameAr();
    }

    private static String unavailableEn() {
        return "Unavailable";
    }

    private static String unavailableAr() {
        return "غير متاح";
    }

    private List<ManagementOrderOfferSnapshot> loadOffers(UUID orderId) {
        if (jdbc == null) {
            return List.of();
        }
        return jdbc.query("""
                SELECT offer_id, offer_code, title_en, title_ar, discount_amount,
                       explanation_en, explanation_ar
                FROM order_offer_snapshots WHERE order_id = ? ORDER BY priority, id
                """, (result, row) -> new ManagementOrderOfferSnapshot(
                        result.getObject("offer_id", UUID.class),
                        result.getString("offer_code"),
                        result.getString("title_en"),
                        result.getString("title_ar"),
                        result.getBigDecimal("discount_amount"),
                        result.getString("explanation_en"),
                        result.getString("explanation_ar")),
                orderId);
    }

    private static BigDecimal share(BigDecimal part, BigDecimal whole, BigDecimal amount) {
        BigDecimal numerator = part == null ? BigDecimal.ZERO : part;
        BigDecimal denominator = whole == null ? BigDecimal.ZERO : whole;
        BigDecimal total = amount == null ? BigDecimal.ZERO : amount;
        if (denominator.signum() <= 0 || total.signum() == 0) {
            return BigDecimal.ZERO.setScale(4);
        }
        return total.multiply(numerator).divide(denominator, 4, RoundingMode.HALF_UP);
    }

    private void authorize(Order order, CurrentUser user) {
        boolean hasNarrowScope = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty()
                || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        RequiredScope scope = null;
        if (order.getKitchenId() != null
                && user.allowedKitchenIds().contains(order.getKitchenId())) {
            scope = RequiredScope.kitchen(order.getKitchenId());
        } else if (order.getOutletId() != null
                && user.allowedOutletIds().contains(order.getOutletId())) {
            scope = RequiredScope.outlet(order.getOutletId());
        } else if (order.getBrandId() != null
                && user.allowedBrandIds().contains(order.getBrandId())) {
            scope = RequiredScope.brand(order.getBrandId());
        } else if (order.getLegalEntityId() != null
                && user.allowedLegalEntityIds().contains(order.getLegalEntityId())) {
            scope = RequiredScope.legalEntity(order.getLegalEntityId());
        } else if (user.isCeo() || !hasNarrowScope) {
            scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        }
        if (scope == null) {
            permissionService.require(user, ORDER_READ,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, ORDER_READ, scope);
    }

    private static ManagementOrderItemModifierDetail modifierDetail(OrderItemModifier modifier) {
        return new ManagementOrderItemModifierDetail(modifier.getId(), modifier.getModifierId(),
                modifier.getModifierNameSnapshotEn(), modifier.getModifierNameSnapshotAr(),
                modifier.getPriceDeltaSnapshot());
    }

    private static ManagementOrderItemSpecificationDetail specificationDetail(
            OrderItemSpecificationOption option) {
        return new ManagementOrderItemSpecificationDetail(
                option.getId(), option.getSpecificationId(), option.getOptionId(),
                option.getSpecificationNameSnapshotEn(), option.getSpecificationNameSnapshotAr(),
                option.getOptionNameSnapshotEn(), option.getOptionNameSnapshotAr(),
                option.getPriceDeltaSnapshot());
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
