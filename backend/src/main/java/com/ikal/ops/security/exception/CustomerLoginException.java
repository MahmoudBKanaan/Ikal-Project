package com.ikal.ops.security.exception;

import com.ikal.ops.common.api.ErrorCodes;
import org.springframework.security.core.AuthenticationException;

/** Stable, client-safe customer login failures that customer sign-in clients can distinguish. */
public final class CustomerLoginException extends AuthenticationException {

    private final String errorCode;

    private CustomerLoginException(String errorCode) {
        super("Customer login failed");
        this.errorCode = errorCode;
    }

    public static CustomerLoginException emailNotRegistered() {
        return new CustomerLoginException(ErrorCodes.CUSTOMER_LOGIN_EMAIL_NOT_REGISTERED);
    }

    public static CustomerLoginException usernameNotRegistered() {
        return new CustomerLoginException(ErrorCodes.CUSTOMER_LOGIN_USERNAME_NOT_REGISTERED);
    }

    public static CustomerLoginException mobileNotRegistered() {
        return new CustomerLoginException(ErrorCodes.CUSTOMER_LOGIN_MOBILE_NOT_REGISTERED);
    }

    public static CustomerLoginException wrongPassword() {
        return new CustomerLoginException(ErrorCodes.CUSTOMER_LOGIN_WRONG_PASSWORD);
    }

    public String errorCode() {
        return errorCode;
    }
}
