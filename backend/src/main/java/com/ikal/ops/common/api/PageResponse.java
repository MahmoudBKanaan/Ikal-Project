package com.ikal.ops.common.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * Shared paginated list response utility (SKB §9.5, §13.4 DTO patterns).
 *
 * <p><strong>Add pagination request and response utilities.</strong>
 *
 * <p>Wraps a page of DTO items plus navigation metadata. Use as {@code data} inside {@link
 * ApiResponse}{@code <PageResponse<T>>} for list/search endpoints. Never put JPA entities in
 * {@code content} — map to response DTOs first.
 *
 * <p>Page index is <strong>zero-based</strong>, matching {@link PaginationRequest}.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        boolean empty,
        boolean hasNext,
        boolean hasPrevious
) {

    public PageResponse {
        content = content == null ? List.of() : List.copyOf(content);
        if (page < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to zero");
        }
        if (size < 1) {
            throw new IllegalArgumentException("size must be greater than zero");
        }
        if (totalElements < 0) {
            throw new IllegalArgumentException("totalElements must be greater than or equal to zero");
        }
        if (totalPages < 0) {
            throw new IllegalArgumentException("totalPages must be greater than or equal to zero");
        }
    }

    /**
     * Builds a page response from content and totals, computing navigation flags.
     *
     * @param content items for this page (never entities)
     * @param page zero-based page index
     * @param size page size used for the query
     * @param totalElements total matching rows across all pages
     */
    public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be greater than or equal to zero");
        }
        if (size < 1) {
            throw new IllegalArgumentException("size must be greater than zero");
        }
        if (totalElements < 0) {
            throw new IllegalArgumentException("totalElements must be greater than or equal to zero");
        }
        List<T> items = content == null ? List.of() : List.copyOf(content);
        int totalPages = totalPages(size, totalElements);
        boolean first = page == 0;
        boolean last = totalPages == 0 || page >= totalPages - 1;
        boolean empty = items.isEmpty();
        boolean hasNext = totalPages > 0 && page < totalPages - 1;
        boolean hasPrevious = page > 0 && totalPages > 0;
        return new PageResponse<>(
                items, page, size, totalElements, totalPages, first, last, empty, hasNext, hasPrevious);
    }

    /**
     * Builds a page response using a {@link PaginationRequest} and total count.
     */
    public static <T> PageResponse<T> of(List<T> content, PaginationRequest request, long totalElements) {
        Objects.requireNonNull(request, "request is required");
        return of(content, request.page(), request.size(), totalElements);
    }

    /**
     * Empty page for the given request (zero total elements).
     *
     * <p>Named {@code emptyPage} so it does not clash with the record accessor {@link #empty()}.
     */
    public static <T> PageResponse<T> emptyPage(PaginationRequest request) {
        Objects.requireNonNull(request, "request is required");
        return of(List.of(), request.page(), request.size(), 0L);
    }

    /**
     * Empty first page with default size.
     */
    public static <T> PageResponse<T> emptyPage() {
        return emptyPage(PaginationRequest.defaults());
    }

    /**
     * Maps a Spring Data {@link Page} of already-mapped DTOs into {@link PageResponse}.
     */
    public static <T> PageResponse<T> from(Page<T> springPage) {
        Objects.requireNonNull(springPage, "springPage is required");
        int pageSize = springPage.getSize() == 0 ? PaginationRequest.DEFAULT_PAGE_SIZE : springPage.getSize();
        return of(List.copyOf(springPage.getContent()), springPage.getNumber(), pageSize, springPage.getTotalElements());
    }

    /**
     * Maps a Spring Data page of entities/projections through a mapper to DTOs.
     */
    public static <S, T> PageResponse<T> from(Page<S> springPage, Function<? super S, ? extends T> mapper) {
        Objects.requireNonNull(springPage, "springPage is required");
        Objects.requireNonNull(mapper, "mapper is required");
        List<T> mapped = new ArrayList<>(springPage.getNumberOfElements());
        for (S item : springPage.getContent()) {
            mapped.add(mapper.apply(item));
        }
        int pageSize = springPage.getSize() == 0 ? PaginationRequest.DEFAULT_PAGE_SIZE : springPage.getSize();
        return of(mapped, springPage.getNumber(), pageSize, springPage.getTotalElements());
    }

    /**
     * Maps content items to another type, preserving pagination metadata.
     */
    public <R> PageResponse<R> map(Function<? super T, ? extends R> mapper) {
        Objects.requireNonNull(mapper, "mapper is required");
        List<R> mapped = new ArrayList<>(content.size());
        for (T item : content) {
            mapped.add(mapper.apply(item));
        }
        return new PageResponse<>(
                List.copyOf(mapped),
                page,
                size,
                totalElements,
                totalPages,
                first,
                last,
                mapped.isEmpty(),
                hasNext,
                hasPrevious);
    }

    /**
     * Number of pages for {@code totalElements} at the given {@code size}.
     *
     * @return {@code 0} when {@code totalElements == 0}
     */
    public static int totalPages(int size, long totalElements) {
        if (size < 1) {
            throw new IllegalArgumentException("size must be greater than zero");
        }
        if (totalElements < 0) {
            throw new IllegalArgumentException("totalElements must be greater than or equal to zero");
        }
        if (totalElements == 0L) {
            return 0;
        }
        long pages = (totalElements + (long) size - 1L) / (long) size;
        if (pages > Integer.MAX_VALUE) {
            throw new ArithmeticException("totalPages exceeds Integer.MAX_VALUE");
        }
        return (int) pages;
    }

    /**
     * Number of items on this page.
     */
    public int numberOfElements() {
        return content.size();
    }
}
