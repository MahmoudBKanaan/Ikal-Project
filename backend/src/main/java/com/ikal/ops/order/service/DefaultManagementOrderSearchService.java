package com.ikal.ops.order.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.search.DefaultPhoneOrderNumberNormalizationService;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import com.ikal.ops.order.dto.OrderSearchQuery;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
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

    public DefaultManagementOrderSearchService(
            OrderRepository orderRepository, PermissionService permissionService) {
        this(orderRepository, permissionService,
                new DefaultPhoneOrderNumberNormalizationService());
    }

    @Autowired
    public DefaultManagementOrderSearchService(
            OrderRepository orderRepository, PermissionService permissionService,
            PhoneOrderNumberNormalizationService numberNormalization) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.numberNormalization = Objects.requireNonNull(
                numberNormalization, "numberNormalization is required");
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
                        query.customerId(), query.salesChannelId(), query.status(), query.orderType(),
                        query.placedFrom(), query.placedTo(), broadAccess, legalEntities,
                        brands, outlets, kitchens,
                        query.pagination().toPageable())
                : orderRepository.searchManagementOrdersByCustomer(
                        user.ikalCompanyId(), query.legalEntityId(), query.brandId(),
                        query.outletId(), query.kitchenId(), query.customerId(),
                        query.salesChannelId(), query.status(), query.orderType(),
                        query.placedFrom(), query.placedTo(),
                        ArabicSearchNormalizer.normalizeForSearch(rawCustomerQuery),
                        normalizedPhoneQuery(rawCustomerQuery), broadAccess, legalEntities,
                        brands, outlets, kitchens, query.pagination().toPageable());
        Page<ManagementOrderSummary> result = orders.map(ManagementOrderSummary::from);
        return PageResponse.from(result);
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
