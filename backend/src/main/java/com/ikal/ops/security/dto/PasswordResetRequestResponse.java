package com.ikal.ops.security.dto;

/** Deliberately generic to avoid disclosing whether an email address is registered. */
public record PasswordResetRequestResponse(boolean accepted) {
    public static PasswordResetRequestResponse acceptedResponse() {
        return new PasswordResetRequestResponse(true);
    }
}
