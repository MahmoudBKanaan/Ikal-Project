package com.ikal.ops.common.api;

/**
 * Maximum page-size enforcement for list/search pagination (SKB §9.5).
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 *
 * <p>Clients must not request more rows per page than the configured maximum. Oversized requests
 * are <strong>rejected</strong> (not silently clamped) so callers cannot bypass limits. Use this
 * utility from {@link PaginationRequest}, service-layer checks, and limit/offset search DTOs.
 *
 * <p>Default maximum is {@link #DEFAULT_MAX_PAGE_SIZE} ({@value #DEFAULT_MAX_PAGE_SIZE}). Override
 * per call with {@link #PageSizeEnforcer(int)} or {@link #enforce(int, int)}. Application property
 * {@code ikal.api.pagination.max-page-size} documents the same default for operators.
 */
public final class PageSizeEnforcer {

    /**
     * Default maximum page size (SKB §9.5 pagination limits).
     *
     * <p>Also exposed as {@link PaginationRequest#MAX_PAGE_SIZE}.
     */
    public static final int DEFAULT_MAX_PAGE_SIZE = 100;

    /** Minimum legal page size (at least one item when a page is requested). */
    public static final int MIN_PAGE_SIZE = 1;

    private static final PageSizeEnforcer DEFAULT = new PageSizeEnforcer(DEFAULT_MAX_PAGE_SIZE);

    private final int maxPageSize;

    /**
     * Creates an enforcer with a custom maximum page size.
     *
     * @param maxPageSize maximum allowed {@code size} / {@code limit} (must be {@code >= 1})
     */
    public PageSizeEnforcer(int maxPageSize) {
        if (maxPageSize < MIN_PAGE_SIZE) {
            throw new IllegalArgumentException("maxPageSize must be greater than or equal to " + MIN_PAGE_SIZE);
        }
        this.maxPageSize = maxPageSize;
    }

    /**
     * Shared enforcer using {@link #DEFAULT_MAX_PAGE_SIZE}.
     */
    public static PageSizeEnforcer defaults() {
        return DEFAULT;
    }

    /**
     * Configured maximum page size for this enforcer instance.
     */
    public int maxPageSize() {
        return maxPageSize;
    }

    /**
     * Returns {@code true} when {@code size} is between {@link #MIN_PAGE_SIZE} and this enforcer's
     * maximum (inclusive).
     */
    public boolean isWithinLimit(int size) {
        return size >= MIN_PAGE_SIZE && size <= maxPageSize;
    }

    /**
     * Enforces the maximum page size: returns {@code size} when valid.
     *
     * @throws IllegalArgumentException if {@code size < 1} or {@code size > maxPageSize}
     */
    public int enforce(int size) {
        if (size < MIN_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be greater than zero");
        }
        if (size > maxPageSize) {
            throw new IllegalArgumentException(
                    "size must not exceed maximum page size of " + maxPageSize);
        }
        return size;
    }

    /**
     * Enforces using an explicit maximum (does not use this instance's max).
     *
     * @throws IllegalArgumentException if size is out of bounds or {@code maxPageSize < 1}
     */
    public static int enforce(int size, int maxPageSize) {
        return new PageSizeEnforcer(maxPageSize).enforce(size);
    }

    /**
     * Enforces using {@link #DEFAULT_MAX_PAGE_SIZE}.
     */
    public static int enforceDefault(int size) {
        return DEFAULT.enforce(size);
    }

    /**
     * Enforces a positive limit/offset-style page size (alias of {@link #enforce(int)} for
     * search DTOs that name the field {@code limit}).
     */
    public int enforceLimit(int limit) {
        try {
            return enforce(limit);
        } catch (IllegalArgumentException ex) {
            String message = ex.getMessage();
            if (message != null && message.startsWith("size ")) {
                throw new IllegalArgumentException(message.replaceFirst("size ", "limit "), ex);
            }
            throw ex;
        }
    }

    /**
     * Enforces limit with the default maximum.
     */
    public static int enforceDefaultLimit(int limit) {
        return DEFAULT.enforceLimit(limit);
    }

    /**
     * Resolves a nullable size: {@code null} → {@code defaultSize}, then enforces the maximum.
     *
     * @param size requested size, or {@code null}
     * @param defaultSize value when {@code size} is null (must itself be within limits)
     */
    public int resolveAndEnforce(Integer size, int defaultSize) {
        int resolvedDefault = enforce(defaultSize);
        if (size == null) {
            return resolvedDefault;
        }
        return enforce(size);
    }
}
