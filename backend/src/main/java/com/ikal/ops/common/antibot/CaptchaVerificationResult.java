package com.ikal.ops.common.antibot;

import java.util.Objects;

/** Safe result that never contains the raw challenge token or provider response. */
public record CaptchaVerificationResult(boolean accepted, Status status) {
    public CaptchaVerificationResult {
        Objects.requireNonNull(status, "status is required");
        if (accepted != (status == Status.VERIFIED || status == Status.NOT_REQUIRED)) {
            throw new IllegalArgumentException("accepted flag and status are inconsistent");
        }
    }

    public static CaptchaVerificationResult verified() {
        return new CaptchaVerificationResult(true, Status.VERIFIED);
    }

    public static CaptchaVerificationResult notRequired() {
        return new CaptchaVerificationResult(true, Status.NOT_REQUIRED);
    }

    public static CaptchaVerificationResult rejected() {
        return new CaptchaVerificationResult(false, Status.REJECTED);
    }

    public static CaptchaVerificationResult providerUnavailable() {
        return new CaptchaVerificationResult(false, Status.PROVIDER_UNAVAILABLE);
    }

    public enum Status { VERIFIED, NOT_REQUIRED, REJECTED, PROVIDER_UNAVAILABLE }
}
