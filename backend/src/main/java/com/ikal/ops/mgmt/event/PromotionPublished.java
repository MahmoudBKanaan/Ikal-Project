package com.ikal.ops.mgmt.event;

import java.util.Objects;
import java.util.UUID;

public record PromotionPublished(UUID companyId, UUID promotionId, UUID brandId,
        String titleEn, String titleAr, UUID actorUserId) {
    public PromotionPublished {
        Objects.requireNonNull(companyId);
        Objects.requireNonNull(promotionId);
        Objects.requireNonNull(titleEn);
        Objects.requireNonNull(titleAr);
        Objects.requireNonNull(actorUserId);
    }
}
