package com.ikal.ops.payment.dto;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public record PaymentSearchQuery(
        UUID orderId,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId,
        PaymentStatus status,
        String provider,
        Instant createdFrom,
        Instant createdTo,
        PaginationRequest pagination) {
    public PaymentSearchQuery {
        pagination = pagination == null ? PaginationRequest.defaults() : pagination;
        provider = provider == null || provider.isBlank()
                ? null : provider.trim().toUpperCase(Locale.ROOT);
        if (provider != null && (!provider.matches("[A-Za-z0-9_-]{1,100}"))) {
            throw new IllegalArgumentException("provider is invalid");
        }
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must not be after createdTo");
        }
    }
}
