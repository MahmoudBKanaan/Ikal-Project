package com.ikal.ops.order.service;

import com.ikal.ops.kitchen.service.KitchenReceiptPrintService;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Continues a manual acceptance through kitchen dispatch and preparation atomically. */
@Service
public class AcceptedOrderAutomation {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcceptedOrderAutomation.class);
    private final KitchenReceiptPrintService printing;
    private final OrderKitchenDispatchService dispatch;
    private final OrderPreparingService preparing;

    public AcceptedOrderAutomation(KitchenReceiptPrintService printing,
            OrderKitchenDispatchService dispatch, OrderPreparingService preparing) {
        this.printing = Objects.requireNonNull(printing);
        this.dispatch = Objects.requireNonNull(dispatch);
        this.preparing = Objects.requireNonNull(preparing);
    }

    public OrderTransitionResult start(UUID orderId, CurrentUser user) {
        dispatch.sendToKitchen(orderId, user);
        OrderTransitionResult result = preparing.markPreparing(orderId, user);
        enqueueReceiptAfterCommit(orderId, user.ikalCompanyId());
        return result;
    }

    private void enqueueReceiptAfterCommit(UUID orderId, UUID companyId) {
        Runnable enqueue = () -> {
            try {
                printing.enqueue(orderId, companyId);
            } catch (RuntimeException failure) {
                LOGGER.warn("Kitchen receipt could not be queued after order acceptance "
                        + "[orderId={}, reason={}]", orderId,
                        failure.getClass().getSimpleName());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() { enqueue.run(); }
                    });
        } else {
            enqueue.run();
        }
    }
}
