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
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderRepository;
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
    @Mock private Customer customer;
    @Mock private Order order;
    @Mock private OrderItem item;
    @Mock private OrderItemModifier modifier;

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

        CustomerOrderDetailResponse result = service().getOrder(orderId, user);

        assertThat(result.id()).isEqualTo(orderId);
        assertThat(result.grandTotal()).isEqualByComparingTo("42.0000");
        assertThat(result.items()).singleElement().satisfies(line -> {
            assertThat(line.nameEn()).isEqualTo("Snapshot");
            assertThat(line.nameAr()).isEqualTo("صنف محفوظ");
            assertThat(line.modifiers()).singleElement()
                    .satisfies(value -> assertThat(value.nameAr()).isEqualTo("إضافة"));
        });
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
                        "integrationAccountId", "deletedAt", "version");
    }

    private DefaultCustomerOrderDetailService service() {
        return new DefaultCustomerOrderDetailService(customers, orders, items, modifiers);
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
    }
}
