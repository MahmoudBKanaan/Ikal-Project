package com.ikal.ops.common.api;

import com.ikal.ops.common.context.RequestContextHolder;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Standard API response envelope (SKB §15.1, §15.3).
 *
 * <p><strong>Ensure request ID is included in every response meta.</strong> Every success and
 * failure factory produces {@link ApiMeta} with a non-null {@code requestId} (from
 * {@link com.ikal.ops.common.context.RequestContext} when available, otherwise generated or
 * caller-supplied).
 *
 * <p><strong>Update all {@code ApiResponse.success} and {@code ApiResponse.failure} factory methods
 * to include direction.</strong> Every factory builds {@link ApiMeta} with {@code direction}
 * ({@code LTR}/{@code RTL}) per SKB §8.8 / §15.3 — never omit direction from response meta.
 */
public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        ApiMeta meta
) {

    public ApiResponse {
        meta = Objects.requireNonNull(meta, "meta is required");
        // Ensure request ID is included in every response meta (SKB §15.3 / §9.5).
        Objects.requireNonNull(meta.requestId(), "meta.requestId is required");
        Objects.requireNonNull(meta.direction(), "meta.direction is required");
        if (success && error != null) {
            throw new IllegalArgumentException("success response must not contain an error");
        }
        if (!success && error == null) {
            throw new IllegalArgumentException("failure response must contain an error");
        }
    }

    // --- success factories (always include requestId + direction on meta) ---

    /**
     * Success with meta from the current {@link com.ikal.ops.common.context.RequestContext} when
     * present (includes that request's id); otherwise a generated request id and default English
     * locale / LTR direction.
     */
    public static <T> ApiResponse<T> success(T data) {
        return RequestContextHolder.get()
                .map(context -> success(data, context.toApiMeta()))
                .orElseGet(() -> success(data, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }

    /**
     * Success with caller-supplied meta. Meta must already include {@code requestId} and
     * {@code direction}.
     */
    public static <T> ApiResponse<T> success(T data, ApiMeta meta) {
        Objects.requireNonNull(meta, "meta is required");
        requireRequestId(meta);
        requireDirection(meta);
        return new ApiResponse<>(true, data, null, meta);
    }

    /**
     * Success with request id and locale; {@code direction} is derived and always set on meta.
     * {@code requestId} is always included on meta.
     */
    public static <T> ApiResponse<T> success(T data, UUID requestId, String locale) {
        Objects.requireNonNull(requestId, "requestId is required");
        return success(data, ApiMeta.now(requestId, locale));
    }

    /**
     * Success with explicit direction (normalized to LTR/RTL) on meta.
     * {@code requestId} is always included on meta.
     */
    public static <T> ApiResponse<T> success(T data, UUID requestId, String locale, String direction) {
        Objects.requireNonNull(requestId, "requestId is required");
        return success(data, ApiMeta.of(requestId, Instant.now(), locale, direction));
    }

    // --- failure factories (always include requestId + direction on meta) ---

    /**
     * Failure with meta from the current {@link com.ikal.ops.common.context.RequestContext} when
     * present; otherwise a generated request id and default English locale / LTR direction.
     */
    public static <T> ApiResponse<T> failure(ApiError error) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.<T>failure(error, context.toApiMeta()))
                .orElseGet(() -> ApiResponse.<T>failure(error, UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }

    /**
     * Failure with caller-supplied meta. Meta must already include {@code requestId} and
     * {@code direction}.
     */
    public static <T> ApiResponse<T> failure(ApiError error, ApiMeta meta) {
        Objects.requireNonNull(error, "error is required");
        Objects.requireNonNull(meta, "meta is required");
        requireRequestId(meta);
        requireDirection(meta);
        return new ApiResponse<>(false, null, error, meta);
    }

    /**
     * Failure with request id and locale; {@code direction} is derived and always set on meta.
     * {@code requestId} is always included on meta.
     */
    public static <T> ApiResponse<T> failure(ApiError error, UUID requestId, String locale) {
        Objects.requireNonNull(error, "error is required");
        Objects.requireNonNull(requestId, "requestId is required");
        return failure(error, ApiMeta.now(requestId, locale));
    }

    /**
     * Failure with explicit direction (normalized to LTR/RTL) on meta.
     * {@code requestId} is always included on meta.
     */
    public static <T> ApiResponse<T> failure(ApiError error, UUID requestId, String locale, String direction) {
        Objects.requireNonNull(error, "error is required");
        Objects.requireNonNull(requestId, "requestId is required");
        return failure(error, ApiMeta.of(requestId, Instant.now(), locale, direction));
    }

    /**
     * Ensures request ID is included in every response meta (SKB §15.3 / §9.5).
     */
    private static void requireRequestId(ApiMeta meta) {
        if (meta.requestId() == null) {
            throw new IllegalArgumentException("meta.requestId is required on every ApiResponse");
        }
    }

    private static void requireDirection(ApiMeta meta) {
        if (meta.direction() == null || meta.direction().isBlank()) {
            throw new IllegalArgumentException("meta.direction is required on ApiResponse factories");
        }
    }
}
