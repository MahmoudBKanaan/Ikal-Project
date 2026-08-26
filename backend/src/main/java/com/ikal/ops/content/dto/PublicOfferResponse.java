package com.ikal.ops.content.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Localized, published offer projection for anonymous and customer clients. */
public record PublicOfferResponse(
        UUID id,
        String code,
        String title,
        String titleEn,
        String titleAr,
        String description,
        String descriptionEn,
        String descriptionAr,
        String terms,
        BigDecimal price,
        String currency,
        UUID menuItemId,
        List<UUID> menuItemIds,
        String discountType,
        BigDecimal discountValue,
        BigDecimal minimumSubtotal,
        boolean combinable,
        String imageUrl,
        Instant startsAt,
        Instant endsAt) {
}
