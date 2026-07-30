package com.ikal.ops.common.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Sorting allowlist for a list/search endpoint (SKB §9.5).
 *
 * <p><strong>Add sorting allowlist utilities.</strong>
 *
 * <p>Only fields registered on this allowlist may be used for {@code ORDER BY} / Spring Data
 * sorting. Unknown, blank-but-invalid, or sensitive fields are <strong>rejected</strong> (not
 * silently ignored), preventing SQL injection and sort-by-secret-column attacks.
 *
 * <p>Typical usage:
 *
 * <pre>
 * private static final SortAllowlist SORT = SortAllowlist.builder()
 *     .allow("createdAt", "created_at")
 *     .allow("nameEn", "name_en")
 *     .defaultSort("createdAt", SortDirection.DESC)
 *     .build();
 *
 * ResolvedSort sort = SORT.resolve(request.sort(), request.direction());
 * Pageable pageable = SORT.toPageable(pagination, request.sort(), request.direction());
 * </pre>
 */
public final class SortAllowlist {

    private final Map<String, AllowedSortField> fieldsByKey;
    private final ResolvedSort defaultSort;
    private final int maxSortClauses;

    private SortAllowlist(
            Map<String, AllowedSortField> fieldsByKey, ResolvedSort defaultSort, int maxSortClauses) {
        this.fieldsByKey = Map.copyOf(fieldsByKey);
        this.defaultSort = Objects.requireNonNull(defaultSort, "defaultSort is required");
        if (maxSortClauses < 1) {
            throw new IllegalArgumentException("maxSortClauses must be >= 1");
        }
        this.maxSortClauses = maxSortClauses;
        if (!fieldsByKey.containsKey(defaultSort.apiField().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException(
                    "default sort field must be present on the allowlist: " + defaultSort.apiField());
        }
    }

    /**
     * Starts a builder. At least one allowed field and a default sort are required.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Convenience factory: same API and property names, default ascending on the first field.
     */
    public static SortAllowlist of(String defaultField, String... allowedFields) {
        return of(defaultField, SortDirection.ASC, allowedFields);
    }

    /**
     * Convenience factory with explicit default direction.
     */
    public static SortAllowlist of(String defaultField, SortDirection defaultDirection, String... allowedFields) {
        Objects.requireNonNull(defaultField, "defaultField is required");
        Objects.requireNonNull(defaultDirection, "defaultDirection is required");
        Builder builder = builder();
        Set<String> names = new LinkedHashSet<>();
        if (allowedFields != null) {
            names.addAll(Arrays.asList(allowedFields));
        }
        names.add(defaultField);
        for (String name : names) {
            if (name != null && !name.isBlank()) {
                builder.allow(name);
            }
        }
        return builder.defaultSort(defaultField, defaultDirection).build();
    }

    /**
     * Allowlisted API field names (original casing as registered).
     */
    public Set<String> allowedApiFields() {
        Set<String> names = new LinkedHashSet<>();
        for (AllowedSortField field : fieldsByKey.values()) {
            names.add(field.apiName());
        }
        return Collections.unmodifiableSet(names);
    }

    /**
     * Default sort when the client omits sort parameters.
     */
    public ResolvedSort defaultSort() {
        return defaultSort;
    }

    /**
     * Maximum number of multi-sort clauses accepted from the client.
     */
    public int maxSortClauses() {
        return maxSortClauses;
    }

    /**
     * Whether the API field name is on this allowlist (case-insensitive).
     */
    public boolean isAllowed(String apiField) {
        if (apiField == null || apiField.isBlank()) {
            return false;
        }
        return fieldsByKey.containsKey(apiField.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Looks up an allowlisted field definition.
     */
    public Optional<AllowedSortField> find(String apiField) {
        if (apiField == null || apiField.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(fieldsByKey.get(apiField.trim().toLowerCase(Locale.ROOT)));
    }

    /**
     * Resolves a single sort field + direction. Null/blank field → {@link #defaultSort()}.
     *
     * @throws IllegalArgumentException if the field is not allowlisted or direction is invalid
     */
    public ResolvedSort resolve(String apiField, String direction) {
        SortDirection dir = (apiField == null || apiField.isBlank())
                        && (direction == null || direction.isBlank())
                ? defaultSort.direction()
                : SortDirection.from(direction);
        return resolve(apiField, dir);
    }

    /**
     * Resolves a single sort field with a typed direction.
     */
    public ResolvedSort resolve(String apiField, SortDirection direction) {
        Objects.requireNonNull(direction, "direction is required");
        if (apiField == null || apiField.isBlank()) {
            if (defaultSort.direction() == direction) {
                return defaultSort;
            }
            AllowedSortField field = requireField(defaultSort.apiField());
            return new ResolvedSort(field.apiName(), field.propertyOrColumn(), direction);
        }
        AllowedSortField field = requireField(apiField);
        return new ResolvedSort(field.apiName(), field.propertyOrColumn(), direction);
    }

    /**
     * Resolves multi-sort: comma-separated fields (e.g. {@code createdAt,nameEn}) with one shared
     * direction, or falls back to the default sort when {@code apiFields} is null/blank.
     *
     * @throws IllegalArgumentException if any field is not allowlisted or too many clauses
     */
    public List<ResolvedSort> resolveAll(String apiFields, String direction) {
        SortDirection dir = (apiFields == null || apiFields.isBlank())
                        && (direction == null || direction.isBlank())
                ? defaultSort.direction()
                : SortDirection.from(direction);
        if (apiFields == null || apiFields.isBlank()) {
            return List.of(resolve((String) null, dir));
        }
        String[] parts = apiFields.split(",");
        if (parts.length > maxSortClauses) {
            throw new IllegalArgumentException(
                    "too many sort fields; maximum is " + maxSortClauses);
        }
        List<ResolvedSort> resolved = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                throw new IllegalArgumentException("sort field must not be blank");
            }
            resolved.add(resolve(part.trim(), dir));
        }
        return List.copyOf(resolved);
    }

    /**
     * Requires that {@code apiField} is allowlisted; returns the definition.
     *
     * @throws IllegalArgumentException if not allowlisted
     */
    public AllowedSortField requireField(String apiField) {
        return find(apiField)
                .orElseThrow(() -> new IllegalArgumentException(
                        "sort field is not allowed: " + sanitizeForMessage(apiField)));
    }

    /**
     * Spring Data {@link Sort} for a single client sort request.
     */
    public Sort toSpringSort(String apiField, String direction) {
        return resolve(apiField, direction).toSpringSort();
    }

    /**
     * Spring Data {@link Sort} for multi-field client sort request.
     */
    public Sort toSpringSortAll(String apiFields, String direction) {
        return ResolvedSort.toSpringSort(resolveAll(apiFields, direction));
    }

    /**
     * Combines {@link PaginationRequest} with allowlisted sort into a {@link Pageable}.
     */
    public Pageable toPageable(PaginationRequest pagination, String apiField, String direction) {
        Objects.requireNonNull(pagination, "pagination is required");
        Sort sort = toSpringSort(apiField, direction);
        return PageRequest.of(pagination.page(), pagination.size(), sort);
    }

    /**
     * Combines pagination with multi-field allowlisted sort.
     */
    public Pageable toPageableAll(PaginationRequest pagination, String apiFields, String direction) {
        Objects.requireNonNull(pagination, "pagination is required");
        Sort sort = toSpringSortAll(apiFields, direction);
        return PageRequest.of(pagination.page(), pagination.size(), sort);
    }

    /**
     * Default pageable (default sort, default or given pagination).
     */
    public Pageable toPageable(PaginationRequest pagination) {
        return toPageable(pagination, null, null);
    }

    private static String sanitizeForMessage(String apiField) {
        if (apiField == null) {
            return "null";
        }
        // Avoid reflecting huge/malicious payloads in error messages (still no secrets by policy).
        String trimmed = apiField.trim();
        if (trimmed.length() > 64) {
            return trimmed.substring(0, 64) + "…";
        }
        return trimmed;
    }

    /**
     * Fluent builder for {@link SortAllowlist}.
     */
    public static final class Builder {

        private final Map<String, AllowedSortField> fields = new LinkedHashMap<>();
        private String defaultApiField;
        private SortDirection defaultDirection = SortDirection.ASC;
        private int maxSortClauses = 3;

        private Builder() {
        }

        /**
         * Allows a field where API name equals property/column name.
         */
        public Builder allow(String name) {
            return allow(AllowedSortField.of(name));
        }

        /**
         * Allows a field with a separate internal property/column mapping.
         */
        public Builder allow(String apiName, String propertyOrColumn) {
            return allow(AllowedSortField.of(apiName, propertyOrColumn));
        }

        /**
         * Registers an allowlisted field.
         */
        public Builder allow(AllowedSortField field) {
            Objects.requireNonNull(field, "field is required");
            String key = field.lookupKey();
            if (fields.containsKey(key)) {
                throw new IllegalArgumentException("duplicate allowlisted sort field: " + field.apiName());
            }
            fields.put(key, field);
            return this;
        }

        /**
         * Registers many fields (API name == property).
         */
        public Builder allowAll(Collection<String> names) {
            Objects.requireNonNull(names, "names is required");
            for (String name : names) {
                allow(name);
            }
            return this;
        }

        /**
         * Sets the default sort when the client omits sort parameters.
         */
        public Builder defaultSort(String apiField, SortDirection direction) {
            this.defaultApiField = Objects.requireNonNull(apiField, "apiField is required").trim();
            this.defaultDirection = Objects.requireNonNull(direction, "direction is required");
            return this;
        }

        /**
         * Maximum number of comma-separated sort fields accepted (default 3).
         */
        public Builder maxSortClauses(int maxSortClauses) {
            this.maxSortClauses = maxSortClauses;
            return this;
        }

        /**
         * Builds the allowlist.
         */
        public SortAllowlist build() {
            if (fields.isEmpty()) {
                throw new IllegalStateException("at least one allowlisted sort field is required");
            }
            if (defaultApiField == null || defaultApiField.isBlank()) {
                // First registered field, ASC.
                AllowedSortField first = fields.values().iterator().next();
                defaultApiField = first.apiName();
            }
            AllowedSortField defaultField = fields.get(defaultApiField.toLowerCase(Locale.ROOT));
            if (defaultField == null) {
                throw new IllegalStateException(
                        "default sort field is not on the allowlist: " + defaultApiField);
            }
            ResolvedSort resolvedDefault = new ResolvedSort(
                    defaultField.apiName(), defaultField.propertyOrColumn(), defaultDirection);
            return new SortAllowlist(fields, resolvedDefault, maxSortClauses);
        }
    }
}
