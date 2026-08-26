package com.ikal.ops.security.exception;

import com.ikal.ops.common.api.ErrorCodes;
import org.springframework.security.authentication.BadCredentialsException;

/** Client-safe reset failure that never contains the raw reset credential. */
public final class PasswordResetException extends BadCredentialsException {
    private final String errorCode;

    private PasswordResetException(String errorCode) {
        super("Authentication failed");
        this.errorCode = errorCode;
    }

    public static PasswordResetException invalidOrExpired() {
        return new PasswordResetException(ErrorCodes.PASSWORD_RESET_INVALID);
    }

    public static PasswordResetException alreadyUsed() {
        return new PasswordResetException(ErrorCodes.PASSWORD_RESET_USED);
    }

    public String errorCode() {
        return errorCode;
    }
}
