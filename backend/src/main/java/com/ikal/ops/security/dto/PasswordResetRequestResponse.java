package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Deliberately generic to avoid disclosing whether an email address is registered. */
public record PasswordResetRequestResponse(
        boolean accepted,
        @JsonInclude(JsonInclude.Include.NON_NULL) String developmentToken) {
    public static PasswordResetRequestResponse acceptedResponse() {
        return new PasswordResetRequestResponse(true, null);
    }

    public static PasswordResetRequestResponse acceptedResponse(String developmentToken) {
        return new PasswordResetRequestResponse(true, developmentToken);
    }
}
