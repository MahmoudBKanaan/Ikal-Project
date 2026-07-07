package com.ikal.ops.common.api;

import java.util.Map;
import java.util.Set;

public final class ErrorCodes {

    public static final String VALIDATION_FAILED = "validation.failed";
    public static final String REQUEST_INVALID = "request.invalid";
    public static final String SECURITY_ACCESS_DENIED = "security.access_denied";
    public static final String INTERNAL_ERROR = "internal.error";
    public static final String NOT_FOUND_OR_ACCESS_DENIED = "resource.not_found_or_access_denied";

    private static final Map<String, String> MESSAGE_KEYS = Map.of(
            VALIDATION_FAILED, "error.validation.failed",
            REQUEST_INVALID, "error.request.invalid",
            SECURITY_ACCESS_DENIED, "error.access.denied",
            INTERNAL_ERROR, "error.internal",
            NOT_FOUND_OR_ACCESS_DENIED, "error.not_found_or_access_denied"
    );

    private ErrorCodes() {
    }

    public static Set<String> standardCodes() {
        return MESSAGE_KEYS.keySet();
    }

    public static String messageKey(String errorCode) {
        return MESSAGE_KEYS.getOrDefault(errorCode, errorCode);
    }
}
