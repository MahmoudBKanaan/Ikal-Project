package com.ikal.ops.common.api;

import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Shared pagination request utility for list/search endpoints (SKB §9.5).
 *
 * <p><strong>Add pagination request and response utilities.</strong>
 *
 * <p><strong>Add maximum page-size enforcement.</strong> Page {@code size} is enforced via {@link
 * PageSizeEnforcer} — values above the maximum are <strong>rejected</strong> (not clamped).
 *
 * <p>Page index is <strong>zero-based</strong>. Null query parameters resolve to defaults via
 * {@link #of(Integer, Integer)}. Bounds:
 *
 * <ul>
 *   <li>{@code page >= 0}
 *   <li>{@code size >= }{@link PageSizeEnforcer#MIN_PAGE_SIZE}
 *   <li>{@code size <= }{@link #MAX_PAGE_SIZE}
 * </ul>
 *
 * <p>Use as query parameters on list endpoints, or compose into module search requests. Convert to
 * Spring Data with {@link #toPageable()}.
 */
public record PaginationRequest(int page, int size) {

    /** Default page index (first page). */
    public static final int DEFAULT_PAGE = 0;

    /** Default page size when the client omits {@code size}. */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /**
     * Maximum allowed page size (SKB §9.5). Same as {@link
     * PageSizeEnforcer#DEFAULT_MAX_PAGE_SIZE}. Enforced on construction.
     */
    public static final int MAX_PAGE_SIZE = PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE;

    public PaginationRequest {
        if (page < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to zero");
        }
        // Maximum page-size enforcement (reject oversize; do not clamp).
        PageSizeEnforcer.enforceDefault(size);
    }

    /**
     * Builds a request with defaults for null arguments and enforces maximum page size.
     *
     * @param page zero-based page index, or {@code null} for {@link #DEFAULT_PAGE}
     * @param size page size, or {@code null} for {@link #DEFAULT_PAGE_SIZE}
     */
    public static PaginationRequest of(Integer page, Integer size) {
        int resolvedPage = page == null ? DEFAULT_PAGE : page;
        int resolvedSize =
                PageSizeEnforcer.defaults().resolveAndEnforce(size, DEFAULT_PAGE_SIZE);
        return new PaginationRequest(resolvedPage, resolvedSize);
    }

    /**
     * Default pagination ({@link #DEFAULT_PAGE}, {@link #DEFAULT_PAGE_SIZE}).
     */
    public static PaginationRequest defaults() {
        return new PaginationRequest(DEFAULT_PAGE, DEFAULT_PAGE_SIZE);
    }

    /**
     * Row offset for SQL / repository queries: {@code page * size}.
     *
     * @throws ArithmeticException if the product overflows {@code int}
     */
    public int offset() {
        return Math.multiplyExact(page, size);
    }

    /**
     * Long offset for large result sets.
     */
    public long offsetAsLong() {
        return Math.multiplyExact((long) page, (long) size);
    }

    /**
     * Spring Data {@link Pageable} for repository methods (unsorted). Prefer {@link
     * SortAllowlist#toPageable(PaginationRequest, String, String)} when clients may supply sort.
     * Page size has already been maximum-enforced.
     */
    public Pageable toPageable() {
        return PageRequest.of(page, size);
    }

    /**
     * Spring Data {@link Pageable} with an already allowlist-resolved {@link
     * org.springframework.data.domain.Sort}.
     */
    public Pageable toPageable(org.springframework.data.domain.Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return toPageable();
        }
        return PageRequest.of(page, size, sort);
    }

    /**
     * Spring Data {@link Pageable} using a {@link ResolvedSort} from {@link SortAllowlist}.
     */
    public Pageable toPageable(ResolvedSort sort) {
        Objects.requireNonNull(sort, "sort is required");
        return PageRequest.of(page, size, sort.toSpringSort());
    }

    /**
     * Returns a copy with the given page index (same size).
     */
    public PaginationRequest withPage(int newPage) {
        return new PaginationRequest(newPage, size);
    }

    /**
     * Returns a copy with the given size (same page); maximum page size is re-enforced.
     */
    public PaginationRequest withSize(int newSize) {
        return new PaginationRequest(page, newSize);
    }

    /**
     * Whether this request is the first page.
     */
    public boolean isFirstPage() {
        return page == 0;
    }

    @Override
    public String toString() {
        return "PaginationRequest[page=" + page + ", size=" + size + "]";
    }

    /**
     * Validates raw page/size without applying defaults (for service-layer checks).
     * Enforces maximum page size.
     */
    public static void validate(int page, int size) {
        new PaginationRequest(page, size);
    }

    /**
     * Validates size alone against the default maximum (page-size-only check).
     */
    public static void validatePageSize(int size) {
        PageSizeEnforcer.enforceDefault(size);
    }
}
