package com.ikal.ops.common.antibot;

import org.springframework.util.StringUtils;

/** Untrusted challenge data supplied by a public-form client. */
public record PublicFormCaptchaChallenge(String token, String expectedAction, String clientIp) {
    private static final int MAX_TOKEN_LENGTH = 4096;
    private static final int MAX_ACTION_LENGTH = 64;

    public PublicFormCaptchaChallenge {
        token = requireText(token, "token", MAX_TOKEN_LENGTH);
        expectedAction = requireText(expectedAction, "expectedAction", MAX_ACTION_LENGTH);
        if (!expectedAction.matches("^[a-z0-9][a-z0-9._-]*$")) {
            throw new IllegalArgumentException("expectedAction has an invalid format");
        }
        clientIp = StringUtils.hasText(clientIp) ? clientIp.trim() : null;
        if (clientIp != null && clientIp.length() > 45) {
            throw new IllegalArgumentException("clientIp is too long");
        }
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.length() > maximumLength) throw new IllegalArgumentException(field + " is too long");
        return normalized;
    }

    @Override
    public String toString() {
        return "PublicFormCaptchaChallenge[token=[REDACTED], expectedAction=" + expectedAction
                + ", clientIp=" + clientIp + "]";
    }
}
