package com.ikal.ops.common.exception;

/** Raised when an HTTP request body exceeds the configured transport limit. */
public final class RequestBodyTooLargeException extends RuntimeException {
    public RequestBodyTooLargeException() {
        super("Request body exceeds the configured limit");
    }
}
