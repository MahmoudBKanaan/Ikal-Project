package com.ikal.ops.complaint.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.Locale;

/** SKB v3 complaint workflow states. */
public enum ComplaintStatus {
    OPEN,
    IN_REVIEW,
    WAITING_CUSTOMER,
    RESOLVED,
    REJECTED,
    CLOSED;

    /** Parses a public API status using only the controlled SKB lifecycle values. */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ComplaintStatus fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("status is required");
        }
        String normalized = value.trim()
                .replace('-', '_')
                .replace(' ', '_')
                .toUpperCase(Locale.ROOT);
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("unsupported complaint status", exception);
        }
    }

    public boolean canTransitionTo(ComplaintStatus target) {
        if (target == null) return false;
        if (this == target) return true;
        return switch (this) {
            case OPEN -> target == IN_REVIEW || target == WAITING_CUSTOMER
                    || target == REJECTED || target == CLOSED;
            case IN_REVIEW -> target == WAITING_CUSTOMER
                    || target == RESOLVED || target == REJECTED || target == CLOSED;
            case WAITING_CUSTOMER -> target == IN_REVIEW || target == RESOLVED
                    || target == REJECTED || target == CLOSED;
            case RESOLVED, REJECTED -> target == CLOSED || target == IN_REVIEW;
            case CLOSED -> false;
        };
    }
}
