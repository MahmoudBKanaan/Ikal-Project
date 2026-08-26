package com.ikal.ops.notification.service;

import static org.mockito.Mockito.verify;

import com.ikal.ops.mgmt.event.PromotionPublished;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PromotionPublishedPushListenerTest {
    @Test
    void forwardsPublishedPromotionWithItsBrandScope() {
        CustomerPushDeliveryService delivery = org.mockito.Mockito.mock(
                CustomerPushDeliveryService.class);
        PromotionPublished event = new PromotionPublished(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "Offer", "عرض", UUID.randomUUID());

        new PromotionPublishedPushListener(delivery).onPublished(event);

        verify(delivery).broadcastOffer(event.companyId(), event.brandId(), event.promotionId(),
                event.actorUserId());
    }
}
