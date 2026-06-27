package com.edrak.ops.common.api;

import java.util.List;

public record ApiError(
        String code,
        String message,
        String messageAr,
        List<String> details
) {
}

