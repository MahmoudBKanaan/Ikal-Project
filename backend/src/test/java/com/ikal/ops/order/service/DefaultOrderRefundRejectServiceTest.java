package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderRefundRejectServiceTest {
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository history;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;
    @Mock private Order order;

    private DefaultOrderRefundRequestService service;
    private CurrentUser user;
    private UUID orderId;
    private UUID companyId;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        orderId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "finance",
                Set.of("orders.refund.approve"), Set.of());
        service = new DefaultOrderRefundRequestService(
                orders, history, permissions, audits,
                Clock.fixed(Instant.parse("2026-08-23T10:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void rejectsPendingRefundAndRestoresCompletedWithoutProviderCall() {
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(order.getStatus()).thenReturn(OrderStatus.REFUND_REQUESTED);
        when(order.getBrandId()).thenReturn(brandId);
        when(order.getIkalCompanyId()).thenReturn(companyId);

        var result = service.rejectRefund(orderId, "Duplicate capture", user);

        assertThat(result.status()).isEqualTo(OrderStatus.COMPLETED);
        verify(order).rejectRefundRequest();
        verify(history).save(any(OrderStatusHistory.class));
        verify(permissions).require(user, "orders.refund.approve",
                RequiredScope.ikalCompany(companyId));
    }

    @Test
    void duplicateRejectWithoutReasonFailsClosed() {
        assertThatThrownBy(() -> service.rejectRefund(orderId, " ", user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reason");
    }
}
