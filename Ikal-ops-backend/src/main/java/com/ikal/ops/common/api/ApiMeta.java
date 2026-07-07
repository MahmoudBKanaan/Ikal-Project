package com.ikal.ops.common.api;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ApiMeta(
        UUID requestId,
        Instant timestamp,
        String locale
) {

    public static final String DEFAULT_LOCALE = "en";

    public ApiMeta {
        requestId = Objects.requireNonNull(requestId, "requestId is required");
        timestamp = Objects.requireNonNull(timestamp, "timestamp is required");
        locale = normalizeLocale(locale);
    }

    public static ApiMeta now(UUID requestId, String locale) {
        return new ApiMeta(requestId, Instant.now(), locale);
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return DEFAULT_LOCALE;
        }
        return locale.trim().toLowerCase();
    }
}
