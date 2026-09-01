package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.verifyNoInteractions;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.delivery.service.CarrierAssignmentService;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class OrderTransitionServiceContractTest {
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private OutletRepository outlets;
    @Mock private OrderOutletAvailabilityValidator outletAvailabilityValidator;
    @Mock private OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    @Mock private OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;
    @Mock private CarrierAssignmentService carrierAssignments;

    @Test
    void allOrderTransitionServicesRejectMissingInputsBeforeUsingCollaborators() {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "order-manager", Set.of(), Set.of());

        for (TransitionOperation operation : operations()) {
            assertThatNullPointerException()
                    .isThrownBy(() -> operation.execute(null, user))
                    .withMessage("orderId is required");
            assertThatNullPointerException()
                    .isThrownBy(() -> operation.execute(UUID.randomUUID(), null))
                    .withMessage("user is required");
        }

        verifyNoInteractions(orders, histories, outletAvailabilityValidator,
                outlets, kitchenAvailabilityValidator, kitchenStatusTransitionHook, permissions,
                audits, carrierAssignments);
    }

    private List<TransitionOperation> operations() {
        Clock clock = Clock.systemUTC();
        return List.of(
                new DefaultOrderAcceptanceService(
                        orders, histories, outlets, kitchenAvailabilityValidator,
                        permissions, audits, clock)::acceptOrder,
                new DefaultOrderKitchenDispatchService(
                        orders, histories, outletAvailabilityValidator,
                        kitchenAvailabilityValidator,
                        kitchenStatusTransitionHook, permissions, audits, clock)::sendToKitchen,
                new DefaultOrderPreparingService(
                        orders, histories, permissions, kitchenStatusTransitionHook,
                        audits, clock)::markPreparing,
                new DefaultOrderReadyService(
                        orders, histories, permissions, kitchenStatusTransitionHook,
                        carrierAssignments, audits, clock)::markReady,
                new DefaultOrderCompletionService(
                        orders, histories, permissions, kitchenStatusTransitionHook,
                        audits, clock)::completeOrder,
                new DefaultOrderCancellationService(
                        orders, histories, permissions, audits, clock)::cancelOrder,
                new DefaultOrderRefundRequestService(
                        orders, histories, permissions, audits, clock)::requestRefund);
    }

    @FunctionalInterface
    private interface TransitionOperation {
        void execute(UUID orderId, CurrentUser user);
    }
}
