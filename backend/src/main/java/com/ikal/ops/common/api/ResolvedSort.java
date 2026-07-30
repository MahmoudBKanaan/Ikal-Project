package com.ikal.ops.common.api;

import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Sort;

/**
 * Fully resolved, allowlist-validated sort clause (SKB §9.5).
 *
 * <p><strong>Add sorting allowlist utilities.</strong>
 *
 * <p>Always produced by {@link SortAllowlist} — never constructed from unvalidated client field
 * names in services.
 */
public record ResolvedSort(String apiField, String propertyOrColumn, SortDirection direction) {

    public ResolvedSort {
        Objects.requireNonNull(apiField, "apiField is required");
        Objects.requireNonNull(propertyOrColumn, "propertyOrColumn is required");
        Objects.requireNonNull(direction, "direction is required");
    }

    /**
     * Single-order Spring Data {@link Sort}.
     */
    public Sort toSpringSort() {
        return Sort.by(direction.toSpringDirection(), propertyOrColumn);
    }

    /**
     * Combines multiple resolved sorts into one Spring {@link Sort} (stable multi-order).
     */
    public static Sort toSpringSort(List<ResolvedSort> sorts) {
        Objects.requireNonNull(sorts, "sorts is required");
        if (sorts.isEmpty()) {
            return Sort.unsorted();
        }
        Sort sort = sorts.getFirst().toSpringSort();
        for (int i = 1; i < sorts.size(); i++) {
            sort = sort.and(sorts.get(i).toSpringSort());
        }
        return sort;
    }

    /**
     * SQL {@code ORDER BY} fragment using the allowlisted property/column and direction.
     *
     * <p>Only safe after allowlist resolution — never concatenate raw client input.
     */
    public String toSqlOrderBy() {
        return propertyOrColumn + " " + direction.toSql();
    }

    /**
     * Multi-sort SQL {@code ORDER BY} list (comma-separated).
     */
    public static String toSqlOrderBy(List<ResolvedSort> sorts) {
        Objects.requireNonNull(sorts, "sorts is required");
        if (sorts.isEmpty()) {
            throw new IllegalArgumentException("sorts must not be empty for SQL ORDER BY");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sorts.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(sorts.get(i).toSqlOrderBy());
        }
        return sb.toString();
    }
}
