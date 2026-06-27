package com.edrak.ops.common.api;

import java.time.Instant;
import java.util.UUID;

public record ApiMeta(
        UUID requestId,
        Instant timestamp,
        String locale
) {
}

