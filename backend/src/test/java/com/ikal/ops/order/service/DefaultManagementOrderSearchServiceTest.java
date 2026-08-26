package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import com.ikal.ops.order.dto.OrderSearchQuery;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultManagementOrderSearchServiceTest {
    private static final UUID SENTINEL = new UUID(0L, 0L);

    @Mock private OrderRepository orderRepository;
    @Mock private PermissionService permissionService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private Order order;

    @Test
    void projectsTheLatestPaymentMethodAndStatusWithOneBatchLookup() {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of());
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null,
                null, null, null, null, null, null, pagination);
        Payment latestPayment = mock(Payment.class);
        Payment olderPayment = mock(Payment.class);
        when(order.getId()).thenReturn(orderId);
        when(order.getStatus()).thenReturn(OrderStatus.PLACED);
        when(orderRepository.searchManagementOrders(
                companyId, null, null, null, null, null, null, null, false,
                null, null, null, true, Set.of(SENTINEL), Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(SENTINEL), pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(order), pagination.toPageable(), 1));
        when(latestPayment.getOrderId()).thenReturn(orderId);
        when(latestPayment.getMethod()).thenReturn(PaymentMethod.MADA);
        when(latestPayment.getStatus()).thenReturn(PaymentStatus.CAPTURED);
        when(olderPayment.getOrderId()).thenReturn(orderId);
        when(paymentRepository.findLatestCandidatesForOrders(Set.of(orderId), companyId))
                .thenReturn(List.of(latestPayment, olderPayment));

        ManagementOrderSummary summary = new DefaultManagementOrderSearchService(
                orderRepository, permissionService, paymentRepository)
                .search(query, user).content().getFirst();

        assertThat(summary.paymentMethod()).isEqualTo(PaymentMethod.MADA);
        assertThat(summary.paymentStatus()).isEqualTo(PaymentStatus.CAPTURED);
        verify(paymentRepository).findLatestCandidatesForOrders(Set.of(orderId), companyId);
    }

    @Test
    void searchesWithinExplicitBrandAndResolvedScopeWithBoundedPagination() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        PaginationRequest pagination = new PaginationRequest(1, 20);
        OrderSearchQuery query = new OrderSearchQuery(null, brandId, null, null,
                null, null, OrderStatus.PLACED, null, null, null, pagination);
        when(order.getId()).thenReturn(orderId);
        when(order.getStatus()).thenReturn(OrderStatus.PLACED);
        when(orderRepository.searchManagementOrders(
                companyId, null, brandId, null, null, null, null,
                OrderStatus.PLACED, false, null, null, null, false,
                Set.of(SENTINEL), Set.of(brandId), Set.of(SENTINEL), Set.of(SENTINEL),
                pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(order), pagination.toPageable(), 21));

        PageResponse<ManagementOrderSummary> result = service().search(query, user);

        assertThat(result.content()).singleElement()
                .extracting(ManagementOrderSummary::id).isEqualTo(orderId);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(21);
        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.brand(brandId));
    }

    @Test
    void permitsCompanyWideSearchOnlyWhenUserHasNoNarrowerResolvedScope() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of());
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null,
                null, null, null, null, null, null, pagination);
        when(orderRepository.searchManagementOrders(
                companyId, null, null, null, null, null, null, null, false,
                null, null, null, true, Set.of(SENTINEL), Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(SENTINEL), pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

        assertThat(service().search(query, user).content()).isEmpty();

        verify(permissionService).require(user, "orders.order.read",
                RequiredScope.ikalCompany(companyId));
    }

    @Test
    void searchesOrdersByNormalizedArabicCustomerNameWithinResolvedScope() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of());
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null,
                null, null, null, null, null, null, " أَحــمد ", pagination);
        when(orderRepository.searchManagementOrdersByCustomer(
                companyId, null, null, null, null, null, null, null, false,
                null, null, null, "احمد", null, true, Set.of(SENTINEL), Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(SENTINEL), pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

        assertThat(service().search(query, user).content()).isEmpty();

        verify(orderRepository).searchManagementOrdersByCustomer(
                companyId, null, null, null, null, null, null, null, false,
                null, null, null, "احمد", null, true, Set.of(SENTINEL), Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(SENTINEL), pagination.toPageable());
    }

    @Test
    void searchesOrdersByCanonicalPhoneWhenQueryUsesArabicNumerals() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of());
        PaginationRequest pagination = PaginationRequest.defaults();
        String queryText = "٠٥٠١٢٣٤٥٦٧";
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null,
                null, null, null, null, null, null, queryText, pagination);
        when(orderRepository.searchManagementOrdersByCustomer(
                companyId, null, null, null, null, null, null, null, false,
                null, null, null, queryText, "966501234567", true, Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(SENTINEL), Set.of(SENTINEL),
                pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

        assertThat(service().search(query, user).content()).isEmpty();

        verify(orderRepository).searchManagementOrdersByCustomer(
                companyId, null, null, null, null, null, null, null, false,
                null, null, null, queryText, "966501234567", true, Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(SENTINEL), Set.of(SENTINEL),
                pagination.toPageable());
    }

    @Test
    void checksMostSpecificRequestedScopeBeforeSearching() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        OrderSearchQuery query = new OrderSearchQuery(legalEntityId, brandId, outletId,
                kitchenId, null, null, null, null, null, null,
                PaginationRequest.defaults());
        when(orderRepository.searchManagementOrders(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyBoolean(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.anySet(), org.mockito.ArgumentMatchers.anySet(),
                org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageImpl<>(List.of()));

        service().search(query, user);

        verify(permissionService).require(user, "orders.order.read",
                RequiredScope.kitchen(kitchenId));
    }

    @Test
    void outletScopedSearchRemainsNarrowAtRepositoryBoundary() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.OUTLET, outletId)));
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, outletId, null,
                null, null, null, null, null, null, pagination);
        when(orderRepository.searchManagementOrders(
                companyId, null, null, outletId, null, null, null, null, false,
                null, null, null, false, Set.of(SENTINEL), Set.of(SENTINEL),
                Set.of(outletId), Set.of(SENTINEL), pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

        assertThat(service().search(query, user).content()).isEmpty();

        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.outlet(outletId));
    }

    @Test
    void kitchenScopedSearchRemainsNarrowAtRepositoryBoundary() {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, kitchenId,
                null, null, null, null, null, null, pagination);
        when(orderRepository.searchManagementOrders(
                companyId, null, null, null, kitchenId, null, null, null, false,
                null, null, null, false, Set.of(SENTINEL), Set.of(SENTINEL),
                Set.of(SENTINEL), Set.of(kitchenId), pagination.toPageable()))
                .thenReturn(new PageImpl<>(List.of(), pagination.toPageable(), 0));

        assertThat(service().search(query, user).content()).isEmpty();

        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.kitchen(kitchenId));
    }

    @Test
    void validatesDateRangeAndNeverExposesGuestContactInSummary() {
        assertThatThrownBy(() -> new OrderSearchQuery(null, null, null, null,
                null, null, null, null,
                java.time.Instant.parse("2026-07-15T00:00:00Z"),
                java.time.Instant.parse("2026-07-14T00:00:00Z"),
                PaginationRequest.defaults()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("placedFrom must not be after placedTo");
        assertThat(java.util.Arrays.stream(ManagementOrderSummary.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("guestFullName", "guestPhone", "guestEmail", "customerNote");
    }

    private DefaultManagementOrderSearchService service() {
        return new DefaultManagementOrderSearchService(orderRepository, permissionService);
    }

    private static CurrentUser user(UUID companyId, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("orders.order.read"), scopes);
    }
}
