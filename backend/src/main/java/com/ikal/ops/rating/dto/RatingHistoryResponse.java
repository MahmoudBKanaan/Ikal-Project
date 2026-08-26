package com.ikal.ops.rating.dto;

import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.rating.domain.RatingModerationHistory;
import java.time.Instant;
import java.util.UUID;

public record RatingHistoryResponse(RatingStatus fromStatus, RatingStatus toStatus, String action,
        String reason, UUID actorUserId, Instant changedAt) {
    public static RatingHistoryResponse from(RatingModerationHistory history) { return new RatingHistoryResponse(history.getFromStatus(), history.getToStatus(), history.getAction(), history.getReason(), history.getActorUserId(), history.getChangedAt()); }
}
