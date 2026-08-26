package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerOrderDetailServiceTest {
    @Mock private CustomerRepository customers;
    @Mock private OrderRepository orders;
    @Mock private OrderItemRepository items;
    @Mock private OrderItemModifierRepository modifiers;
    @Mock private OrderItemSpecificationOptionRepository specifications;
    @Mock private OutletRepository outlets;
    @Mock private Outlet outlet;
    @Mock private Customer customer;
    @Mock private Order order;
    @Mock private OrderItem item;
    @Mock private OrderItemModifier modifier;
    @Mock private OrderItemSpecificationOption specification;

    @Test
    void returnsOwnedOrderWithImmutableSnapshots() {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId())).thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId()))
                .thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
        when(order.getId()).thenReturn(orderId);
        when(order.getCurrency()).thenReturn("SAR");
        when(order.getGrandTotal()).thenReturn(new BigDecimal("42.0000"));
        when(items.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId)).thenReturn(List.of(item));
        when(item.getId()).thenReturn(itemId);
        when(item.getItemNameSnapshotEn()).thenReturn("Snapshot");
        when(item.getItemNameSnapshotAr()).thenReturn("صنف محفوظ");
        when(modifiers.findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(itemId))
                .thenReturn(List.of(modifier));
        when(modifier.getModifierNameSnapshotAr()).thenReturn("إضافة");
        when(specifications.findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(itemId))
                .thenReturn(List.of(specification));
        when(specification.getSpecificationNameSnapshotEn()).thenReturn("Size");
        when(specification.getSpecificationNameSnapshotAr()).thenReturn("الحجم");
        when(specification.getOptionNameSnapshotEn()).thenReturn("Big");
        when(specification.getOptionNameSnapshotAr()).thenReturn("كبير");
        when(specification.getPriceDeltaSnapshot()).thenReturn(new BigDecimal("2.0000"));

        CustomerOrderDetailResponse result = service().getOrder(orderId, user);

        assertThat(result.id()).isEqualTo(orderId);
        assertThat(result.grandTotal()).isEqualByComparingTo("42.0000");
        assertThat(result.items()).singleElement().satisfies(line -> {
            assertThat(line.nameEn()).isEqualTo("Snapshot");
            assertThat(line.nameAr()).isEqualTo("صنف محفوظ");
            assertThat(line.modifiers()).singleElement()
                    .satisfies(value -> assertThat(value.nameAr()).isEqualTo("إضافة"));
            assertThat(line.specifications()).singleElement().satisfies(value -> {
                assertThat(value.specificationNameEn()).isEqualTo("Size");
                assertThat(value.optionNameAr()).isEqualTo("كبير");
                assertThat(value.priceDelta()).isEqualByComparingTo("2.0000");
            });
        });
    }

    @Test
    void projectsBilingualOutletNameInsteadOfLeavingOnlyTheOutletId() {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId())).thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId()))
                .thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
        when(order.getId()).thenReturn(orderId);
        when(order.getOutletId()).thenReturn(outletId);
        when(order.getCurrency()).thenReturn("SAR");
        when(order.getGrandTotal()).thenReturn(new BigDecimal("42.0000"));
        when(items.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId)).thenReturn(List.of());
        when(outlets.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(outlet.getNameEn()).thenReturn("Luqma Abha");
        when(outlet.getNameAr()).thenReturn("لقمة أبها");
        when(outlet.getLatitude()).thenReturn(new BigDecimal("18.260934"));
        when(outlet.getLongitude()).thenReturn(new BigDecimal("42.617525"));

        CustomerOrderDetailResponse result = namedOutletService().getOrder(orderId, user);

        assertThat(result.outletId()).isEqualTo(outletId);
        assertThat(result.outletNameEn()).isEqualTo("Luqma Abha");
        assertThat(result.outletNameAr()).isEqualTo("لقمة أبها");
        assertThat(result.outletLatitude()).isEqualByComparingTo("18.260934");
        assertThat(result.outletLongitude()).isEqualByComparingTo("42.617525");
    }

    @Test
    void hidesMissingAndAnotherCustomersOrdersWithoutLoadingItems() {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId())).thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        UUID missing = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(missing, user.ikalCompanyId()))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().getOrder(missing, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        UUID foreign = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(foreign, user.ikalCompanyId()))
                .thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(false);
        assertThatThrownBy(() -> service().getOrder(foreign, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(items, never()).findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsMissingOrCrossCompanyCustomerIdentityBeforeOrderLookup() {
        CurrentUser missingCustomerUser = user();
        when(customers.findByAppUserIdAndDeletedAtIsNull(missingCustomerUser.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getOrder(
                        UUID.randomUUID(), missingCustomerUser))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        CurrentUser crossCompanyUser = user();
        when(customers.findByAppUserIdAndDeletedAtIsNull(crossCompanyUser.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service().getOrder(
                        UUID.randomUUID(), crossCompanyUser))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(orders, never()).findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(items, never()).findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void projectionExcludesInternalAndIdentityFields() {
        assertThat(CustomerOrderDetailResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("customerId", "legalEntityId", "kitchenId",
                        "integrationAccountId", "deletedAt", "version")
                .contains("outletNameEn", "outletNameAr", "outletLatitude", "outletLongitude");
    }

    private DefaultCustomerOrderDetailService service() {
        return new DefaultCustomerOrderDetailService(
                customers, orders, items, modifiers, specifications, null);
    }

    private DefaultCustomerOrderDetailService namedOutletService() {
        return new DefaultCustomerOrderDetailService(customers, orders, items, modifiers, outlets);
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
    }
}
