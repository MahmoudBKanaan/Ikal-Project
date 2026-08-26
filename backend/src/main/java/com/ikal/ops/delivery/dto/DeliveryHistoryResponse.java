package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.DeliveryStatus;
import com.ikal.ops.delivery.domain.DeliveryStatusHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DeliveryHistoryResponse(UUID id, DeliveryStatus fromStatus, DeliveryStatus toStatus,
        UUID actorUserId, String reason, BigDecimal latitude, BigDecimal longitude, Instant changedAt) {
    public static DeliveryHistoryResponse from(DeliveryStatusHistory history) {
        return new DeliveryHistoryResponse(history.getId(), history.getFromStatus(), history.getToStatus(),
                history.getActorUserId(), history.getReason(), history.getLatitude(),
                history.getLongitude(), history.getChangedAt());
    }
}
