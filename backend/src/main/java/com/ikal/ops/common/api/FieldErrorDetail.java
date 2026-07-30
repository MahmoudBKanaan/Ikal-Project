package com.ikal.ops.common.api;

import java.util.Objects;

public record FieldErrorDetail(
        String field,
        String code,
        String message,
        Object rejectedValue
) {

    public FieldErrorDetail {
        field = Objects.requireNonNull(field, "field is required");
        code = Objects.requireNonNull(code, "code is required");
        message = Objects.requireNonNull(message, "message is required");
    }

    public static FieldErrorDetail of(String field, String code, String message) {
        return new FieldErrorDetail(field, code, message, null);
    }

    public boolean hasRejectedValue() {
        return rejectedValue != null;
    }
}
