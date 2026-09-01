package com.ikal.ops.common.exception;

/** Signals a stable HTTP 409 resource-conflict response without exposing details. */
public final class ResourceConflictException extends RuntimeException {

    public ResourceConflictException() {
        super("resource conflict");
    }
}
