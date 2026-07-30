package com.ikal.ops.common.api;

import java.util.Locale;

/**
 * Sort direction for list/search endpoints (SKB §9.5 / safe query parameters).
 *
 * <p><strong>Add sorting allowlist utilities.</strong>
 */
public enum SortDirection {
    ASC,
    DESC;

    /**
     * Parses a client direction string. {@code null}/blank defaults to {@link #ASC}.
     *
     * @throws IllegalArgumentException if the value is not a recognized direction
     */
    public static SortDirection from(String raw) {
        if (raw == null || raw.isBlank()) {
            return ASC;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "ASC", "ASCENDING" -> ASC;
            case "DESC", "DESCENDING" -> DESC;
            default -> throw new IllegalArgumentException(
                    "sort direction must be ASC or DESC");
        };
    }

    /**
     * Spring Data direction.
     */
    public org.springframework.data.domain.Sort.Direction toSpringDirection() {
        return this == ASC
                ? org.springframework.data.domain.Sort.Direction.ASC
                : org.springframework.data.domain.Sort.Direction.DESC;
    }

    /**
     * SQL fragment ({@code ASC} / {@code DESC}).
     */
    public String toSql() {
        return name();
    }
}
