package com.edrak.ops.common.api;

import java.time.Instant;
import java.util.UUID;

public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        ApiMeta meta
) {

    public static <T> ApiResponse<T> success(T data, UUID requestId, String locale) {
        return new ApiResponse<>(true, data, null, new ApiMeta(requestId, Instant.now(), locale));
    }

    public static <T> ApiResponse<T> failure(ApiError error, UUID requestId, String locale) {
        return new ApiResponse<>(false, null, error, new ApiMeta(requestId, Instant.now(), locale));
    }
}

