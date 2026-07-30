package com.ikal.ops.common.api;

import java.util.List;
import java.util.Objects;

/**
 * Client-facing error payload inside {@link ApiResponse} (SKB §15.2).
 *
 * <p><strong>Add API tests for Arabic error messages.</strong> Wire-format coverage for Arabic
 * {@code message} / {@code messageAr} under {@code Accept-Language} is in
 * {@code ArabicErrorMessagesApiTest} (SKB §8.1, §8.4, §15.6).
 *
 * <p><strong>Ensure production never returns stack traces.</strong> This record has no stack-trace
 * field. Do not put stack frames, {@code Caused by} chains, or secrets in {@code message}, {@code
 * messageAr}, {@code details}, or field error messages.
 *
 * <p><strong>Ensure production never returns SQL errors.</strong> Do not put SQL statements,
 * JDBC/PSQL vendor messages, constraint names, table or column names, bind parameters, or database
 * error codes in any client-facing field. Data-access failures use catalog {@code internal.error}
 * text only.
 *
 * <p><strong>Ensure production never returns token contents.</strong> Do not put access tokens,
 * refresh tokens, Bearer strings, JWT compact serialization, OTP codes, password-reset token
 * values, or signed URL secrets in any client-facing field. Auth failures use catalog messages
 * only.
 *
 * <p><strong>Ensure production never returns internal secret references.</strong> Do not put
 * secret-manager ARNs/paths, KMS key ARNs, raw passwords, credentialed connection strings, API
 * keys, private-key PEM blocks, cloud access-key ids, webhook signing secrets, or {@code
 * secrets/…} filesystem/env references in any client-facing field.
 */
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
