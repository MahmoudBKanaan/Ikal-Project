package com.ikal.ops.complaint.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.Locale;

/** Controlled complaint classifications for operational routing and reporting. */
public enum ComplaintCategory {
    FOOD_QUALITY,
    ORDER_ACCURACY,
    DELIVERY,
    SERVICE,
    PAYMENT,
    REFUND,
    OTHER;

    /** Parses an API value without allowing arbitrary or database-only categories. */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ComplaintCategory fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("category is required");
        }
        String normalized = value.trim()
                .replace('-', '_')
                .replace(' ', '_')
                .toUpperCase(Locale.ROOT);
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("unsupported complaint category", exception);
        }
    }
}
