package com.ikal.ops.common.api;

import java.util.List;
import java.util.Objects;

public record ApiError(
        String code,
        String message,
        String messageAr,
        List<String> details,
        List<FieldErrorDetail> fieldErrors
) {

    public ApiError(String code, String message, String messageAr, List<String> details) {
        this(code, message, messageAr, details, List.of());
    }

    public ApiError {
        code = Objects.requireNonNull(code, "code is required");
        message = Objects.requireNonNull(message, "message is required");
        details = details == null ? List.of() : List.copyOf(details);
        fieldErrors = fieldErrors == null ? List.of() : List.copyOf(fieldErrors);
    }

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, null, List.of());
    }

    public static ApiError of(String code, String message, String messageAr) {
        return new ApiError(code, message, messageAr, List.of());
    }

    public boolean hasDetails() {
        return !details.isEmpty();
    }

    public boolean hasFieldErrors() {
        return !fieldErrors.isEmpty();
    }

    public boolean hasArabicMessage() {
        return messageAr != null && !messageAr.isBlank();
    }
}
