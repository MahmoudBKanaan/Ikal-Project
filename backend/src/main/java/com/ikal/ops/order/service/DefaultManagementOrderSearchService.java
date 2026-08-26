package com.ikal.ops.order.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.search.DefaultPhoneOrderNumberNormalizationService;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import com.ikal.ops.order.dto.OrderSearchQuery;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.platformorder.domain.SalesChannel;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultManagementOrderSearchService implements ManagementOrderSearchService {
    private static final String ORDER_READ = "orders.order.read";
    private static final UUID EMPTY_SCOPE_SENTINEL = new UUID(0L, 0L);

    private final OrderRepository orderRepository;
    private final PermissionService permissionService;
    private final PhoneOrderNumberNormalizationService numberNormalization;
    private final BrandRepository brandRepository;
    private final OutletRepository outletRepository;
    private final KitchenRepository kitchenRepository;
    private final SalesChannelRepository salesChannelRepository;
    private final PaymentRepository paymentRepository;

    public DefaultManagementOrderSearchService(
            OrderRepository orderRepository, PermissionService permissionService) {
        this(orderRepository, permissionService,
                new DefaultPhoneOrderNumberNormalizationService(), null, null, null, null, null);
    }

    DefaultManagementOrderSearchService(
            OrderRepository orderRepository, PermissionService permissionService,
            PaymentRepository paymentRepository) {
        this(orderRepository, permissionService,
                new DefaultPhoneOrderNumberNormalizationService(), null, null, null, null,
                paymentRepository);
    }

    @Autowired
    public DefaultManagementOrderSearchService(
            OrderRepository orderRepository, PermissionService permissionService,
            PhoneOrderNumberNormalizationService numberNormalization,
            BrandRepository brandRepository,
            OutletRepository outletRepository,
            KitchenRepository kitchenRepository,
            SalesChannelRepository salesChannelRepository,
            PaymentRepository paymentRepository) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.numberNormalization = Objects.requireNonNull(
                numberNormalization, "numberNormalization is required");
        this.brandRepository = brandRepository;
        this.outletRepository = outletRepository;
        this.kitchenRepository = kitchenRepository;
        this.salesChannelRepository = salesChannelRepository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ManagementOrderSummary> search(
            OrderSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        Objects.requireNonNull(user, "user is required");
        requireRequestedScope(query, user);

        Set<UUID> legalEntities = nonEmpty(user.allowedLegalEntityIds());
        Set<UUID> brands = nonEmpty(user.allowedBrandIds());
        Set<UUID> outlets = nonEmpty(user.allowedOutletIds());
        Set<UUID> kitchens = nonEmpty(user.allowedKitchenIds());
        boolean broadAccess = user.isCeo()
                || (user.allowedLegalEntityIds().isEmpty()
                    && user.allowedBrandIds().isEmpty()
                    && user.allowedOutletIds().isEmpty()
                    && user.allowedKitchenIds().isEmpty());
        String rawCustomerQuery = query.customerQuery() == null
                || query.customerQuery().isBlank() ? null : query.customerQuery().trim();
        Page<Order> orders = rawCustomerQuery == null
                ? orderRepository.searchManagementOrders(
                        user.ikalCompanyId(), query.legalEntityId(), query.brandId(),
                        query.outletId(), query.kitchenId(),
                        query.customerId(), query.salesChannelId(), query.status(),
                        query.operationalOnly(), query.orderType(),
                        query.placedFrom(), query.placedTo(), broadAccess, legalEntities,
                        brands, outlets, kitchens,
                        query.pagination().toPageable())
                : orderRepository.searchManagementOrdersByCustomer(
                        user.ikalCompanyId(), query.legalEntityId(), query.brandId(),
                        query.outletId(), query.kitchenId(), query.customerId(),
                        query.salesChannelId(), query.status(), query.operationalOnly(),
                        query.orderType(),
                        query.placedFrom(), query.placedTo(),
                        ArabicSearchNormalizer.normalizeForSearch(rawCustomerQuery),
                        normalizedPhoneQuery(rawCustomerQuery), broadAccess, legalEntities,
                        brands, outlets, kitchens, query.pagination().toPageable());
        Map<UUID, Brand> brandDirectory = directory(orders, Order::getBrandId,
                brandRepository == null ? null : brandRepository::findAllById);
        Map<UUID, Outlet> outletDirectory = directory(orders, Order::getOutletId,
                outletRepository == null ? null : outletRepository::findAllById);
        Map<UUID, Kitchen> kitchenDirectory = directory(orders, Order::getKitchenId,
                kitchenRepository == null ? null : kitchenRepository::findAllById);
        Map<UUID, SalesChannel> channelDirectory = directory(orders, Order::getSalesChannelId,
                salesChannelRepository == null ? null : salesChannelRepository::findAllById);
        Map<UUID, Payment> paymentDirectory = latestPayments(
                orders, user.ikalCompanyId(), paymentRepository);
        Page<ManagementOrderSummary> result = orders.map(order -> {
            Brand brand = lookup(brandDirectory, order.getBrandId());
            Outlet outlet = lookup(outletDirectory, order.getOutletId());
            Kitchen kitchen = lookup(kitchenDirectory, order.getKitchenId());
            SalesChannel channel = lookup(channelDirectory, order.getSalesChannelId());
            Payment payment = lookup(paymentDirectory, order.getId());
            return ManagementOrderSummary.from(order,
                    brand == null ? fallback(order.getBrandId()) : brand.getNameEn(),
                    brand == null ? fallback(order.getBrandId()) : brand.getNameAr(),
                    outlet == null ? fallback(order.getOutletId()) : outlet.getNameEn(),
                    outlet == null ? fallback(order.getOutletId()) : outlet.getNameAr(),
                    kitchen == null ? null : kitchen.getNameEn(),
                    kitchen == null ? null : kitchen.getNameAr(),
                    channel == null ? fallback(order.getSalesChannelId()) : channel.getNameEn(),
                    channel == null ? fallback(order.getSalesChannelId()) : channel.getNameAr(),
                    payment == null ? null : payment.getMethod(),
                    payment == null ? null : payment.getStatus());
        });
        return PageResponse.from(result);
    }

    private static <T> Map<UUID, T> directory(
            Page<Order> orders,
            Function<Order, UUID> idExtractor,
            Function<Iterable<UUID>, Iterable<T>> loader) {
        if (loader == null) return Map.of();
        Set<UUID> ids = orders.getContent().stream()
                .map(idExtractor)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) return Map.of();
        return toIdMap(loader.apply(ids));
    }

    private static <T> Map<UUID, T> toIdMap(Iterable<T> values) {
        Map<UUID, T> result = new java.util.HashMap<>();
        for (T value : values) {
            UUID id = ((com.ikal.ops.common.domain.BaseEntity) value).getId();
            result.put(id, value);
        }
        return result;
    }

    private static Map<UUID, Payment> latestPayments(
            Page<Order> orders, UUID companyId, PaymentRepository paymentRepository) {
        if (paymentRepository == null || orders.isEmpty()) return Map.of();
        Set<UUID> orderIds = orders.getContent().stream()
                .map(Order::getId)
                .collect(Collectors.toSet());
        Map<UUID, Payment> result = new java.util.LinkedHashMap<>();
        paymentRepository.findLatestCandidatesForOrders(orderIds, companyId)
                .forEach(payment -> result.putIfAbsent(payment.getOrderId(), payment));
        return result;
    }

    private static <T> T lookup(Map<UUID, T> directory, UUID id) {
        return id == null ? null : directory.get(id);
    }

    private static String fallback(UUID id) {
        return "Unavailable";
    }

    private String normalizedPhoneQuery(String query) {
        String normalized = numberNormalization.normalizePhone(query);
        return normalized == null || normalized.isEmpty() ? null : normalized;
    }

    private void requireRequestedScope(OrderSearchQuery query, CurrentUser user) {
        if (query.kitchenId() != null) {
            permissionService.require(user, ORDER_READ, RequiredScope.kitchen(query.kitchenId()));
        } else if (query.outletId() != null) {
            permissionService.require(user, ORDER_READ, RequiredScope.outlet(query.outletId()));
        } else if (query.brandId() != null) {
            permissionService.require(user, ORDER_READ, RequiredScope.brand(query.brandId()));
        } else if (query.legalEntityId() != null) {
            permissionService.require(
                    user, ORDER_READ, RequiredScope.legalEntity(query.legalEntityId()));
        } else {
            permissionService.require(
                    user, ORDER_READ, RequiredScope.ikalCompany(user.ikalCompanyId()));
        }
    }

    private static Set<UUID> nonEmpty(Set<UUID> values) {
        return values.isEmpty() ? Set.of(EMPTY_SCOPE_SENTINEL) : values;
    }
}
