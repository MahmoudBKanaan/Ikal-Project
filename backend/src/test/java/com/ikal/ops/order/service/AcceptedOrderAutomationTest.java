package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.kitchen.service.KitchenReceiptPrintService;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Tag("unit")
class AcceptedOrderAutomationTest {
    @Test
    void dispatchesAndStartsPreparationBeforeQueueingTheReceipt() {
        KitchenReceiptPrintService printing = mock(KitchenReceiptPrintService.class);
        OrderKitchenDispatchService dispatch = mock(OrderKitchenDispatchService.class);
        OrderPreparingService preparing = mock(OrderPreparingService.class);
        AcceptedOrderAutomation automation = new AcceptedOrderAutomation(
                printing, dispatch, preparing);
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId,
                "operator", Set.of("orders.order.accept", "orders.order.manage"), Set.of());
        OrderTransitionResult prepared = new OrderTransitionResult(orderId,
                OrderStatus.PREPARING, Instant.parse("2026-08-25T12:00:00Z"));
        when(preparing.markPreparing(orderId, user)).thenReturn(prepared);

        assertThat(automation.start(orderId, user)).isEqualTo(prepared);

        InOrder sequence = inOrder(printing, dispatch, preparing);
        sequence.verify(dispatch).sendToKitchen(orderId, user);
        sequence.verify(preparing).markPreparing(orderId, user);
        sequence.verify(printing).enqueue(orderId, companyId);
    }

    @Test
    void missingPrinterDoesNotRollBackTheOperationalOrderWorkflow() {
        KitchenReceiptPrintService printing = mock(KitchenReceiptPrintService.class);
        OrderKitchenDispatchService dispatch = mock(OrderKitchenDispatchService.class);
        OrderPreparingService preparing = mock(OrderPreparingService.class);
        AcceptedOrderAutomation automation = new AcceptedOrderAutomation(
                printing, dispatch, preparing);
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId,
                "operator", Set.of("orders.order.accept", "orders.order.manage"), Set.of());
        OrderTransitionResult prepared = new OrderTransitionResult(orderId,
                OrderStatus.PREPARING, Instant.parse("2026-08-25T12:00:00Z"));
        when(preparing.markPreparing(orderId, user)).thenReturn(prepared);
        doThrow(new IllegalStateException("Kitchen printer is not configured"))
                .when(printing).enqueue(orderId, companyId);

        assertThat(automation.start(orderId, user)).isEqualTo(prepared);
    }

    @Test
    void defersReceiptQueueingUntilTheAcceptanceTransactionCommits() {
        KitchenReceiptPrintService printing = mock(KitchenReceiptPrintService.class);
        OrderKitchenDispatchService dispatch = mock(OrderKitchenDispatchService.class);
        OrderPreparingService preparing = mock(OrderPreparingService.class);
        AcceptedOrderAutomation automation = new AcceptedOrderAutomation(
                printing, dispatch, preparing);
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId,
                "operator", Set.of("orders.order.accept", "orders.order.manage"), Set.of());
        when(preparing.markPreparing(orderId, user)).thenReturn(new OrderTransitionResult(
                orderId, OrderStatus.PREPARING, Instant.parse("2026-08-25T12:00:00Z")));

        TransactionSynchronizationManager.initSynchronization();
        try {
            automation.start(orderId, user);
            verify(printing, never()).enqueue(orderId, companyId);
            for (TransactionSynchronization synchronization
                    : TransactionSynchronizationManager.getSynchronizations()) {
                synchronization.afterCommit();
            }
            verify(printing).enqueue(orderId, companyId);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
