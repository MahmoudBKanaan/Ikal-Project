package com.ikal.ops.notification.service;

import com.ikal.ops.mgmt.event.PromotionPublished;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PromotionPublishedPushListener {
    private final CustomerPushDeliveryService delivery;
    public PromotionPublishedPushListener(CustomerPushDeliveryService delivery) {
        this.delivery = Objects.requireNonNull(delivery);
    }
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPublished(PromotionPublished event) {
        delivery.broadcastOffer(event.companyId(), event.brandId(), event.promotionId(),
                event.actorUserId());
    }
}
