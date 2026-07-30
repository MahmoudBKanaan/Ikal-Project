package com.ikal.ops.common.api;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One allowlisted sort field for a list/search endpoint (SKB §9.5).
 *
 * <p><strong>Add sorting allowlist utilities.</strong>
 *
 * <p>{@code apiName} is what the client may send (camelCase or snake_case). {@code propertyOrColumn}
 * is the safe internal property / column name used for Spring Data or SQL after allowlist resolution
 * — never take raw client input as a column name.
 */
public record AllowedSortField(String apiName, String propertyOrColumn) {

    /**
     * API field names: letters, digits, underscore only (no dots, spaces, or SQL metacharacters).
     */
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*$");

    public AllowedSortField {
        apiName = requireSafeName(apiName, "apiName");
        propertyOrColumn = requireSafeName(propertyOrColumn, "propertyOrColumn");
    }

    /**
     * Allowlist entry where API name and internal property/column are the same.
     */
    public static AllowedSortField of(String name) {
        return new AllowedSortField(name, name);
    }

    /**
     * Allowlist entry mapping a client API name to an internal property/column.
     */
    public static AllowedSortField of(String apiName, String propertyOrColumn) {
        return new AllowedSortField(apiName, propertyOrColumn);
    }

    /**
     * Case-insensitive lookup key for the API name.
     */
    public String lookupKey() {
        return apiName.toLowerCase(Locale.ROOT);
    }

    private static String requireSafeName(String value, String label) {
        Objects.requireNonNull(value, label + " is required");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        if (!SAFE_NAME.matcher(trimmed).matches()) {
            throw new IllegalArgumentException(
                    label + " must be a simple identifier (letters, digits, underscore)");
        }
        return trimmed;
    }
}
