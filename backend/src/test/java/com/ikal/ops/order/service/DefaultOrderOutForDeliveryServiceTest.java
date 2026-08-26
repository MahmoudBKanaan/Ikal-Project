package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultOrderOutForDeliveryServiceTest {
    @Test
    void movesReadyDeliveryOrderAndRecordsHistory() throws Exception {
        OrderRepository orders = org.mockito.Mockito.mock(OrderRepository.class);
        OrderStatusHistoryRepository histories = org.mockito.Mockito.mock(OrderStatusHistoryRepository.class);
        PermissionService permissions = org.mockito.Mockito.mock(PermissionService.class);
        AuditService audits = org.mockito.Mockito.mock(AuditService.class);
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Order order = deliveryOrder(id, company, brand);
        CurrentUser user = new CurrentUser(actor, company, "manager",
                Set.of("orders.order.manage"), Set.of());
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, company))
                .thenReturn(Optional.of(order));
        Instant now = Instant.parse("2026-08-17T12:00:00Z");

        var result = new DefaultOrderOutForDeliveryService(orders, histories, permissions,
                audits, Clock.fixed(now, ZoneOffset.UTC)).markOutForDelivery(id, user);

        assertThat(result.status()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        verify(permissions).require(user, "orders.order.manage", RequiredScope.ikalCompany(company));
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.READY);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
    }

    private static Order deliveryOrder(UUID id, UUID company, UUID brand) throws Exception {
        Order order = new Order(company, null, brand, null, UUID.randomUUID(), null, UUID.randomUUID(),
                OrderType.DELIVERY, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.TEN, "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        order.place(Instant.parse("2026-08-17T11:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }
}
