package com.ikal.ops.common.api;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        ApiMeta meta
) {

    public ApiResponse {
        meta = Objects.requireNonNull(meta, "meta is required");
        if (success && error != null) {
            throw new IllegalArgumentException("success response must not contain an error");
        }
        if (!success && error == null) {
            throw new IllegalArgumentException("failure response must contain an error");
        }
    }

    public static <T> ApiResponse<T> success(T data, UUID requestId, String locale) {
        return new ApiResponse<>(true, data, null, new ApiMeta(requestId, Instant.now(), locale));
    }

    public static <T> ApiResponse<T> failure(ApiError error, UUID requestId, String locale) {
        return new ApiResponse<>(false, null, error, new ApiMeta(requestId, Instant.now(), locale));
    }
}
