package com.ikal.ops.rating.dto;

import com.ikal.ops.customer.domain.RatingStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RatingSummary(
        UUID id, UUID customerId, UUID orderId, String orderNumber, UUID menuItemId,
        UUID brandId, UUID outletId, UUID kitchenId, Integer rating, String comment,
        RatingStatus status, boolean verifiedPurchase, long reportCount, long openReportCount,
        List<RatingModerationAction> validActions, Instant createdAt, Instant updatedAt) {}
