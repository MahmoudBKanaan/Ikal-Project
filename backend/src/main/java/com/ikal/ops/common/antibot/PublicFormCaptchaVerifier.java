package com.ikal.ops.common.antibot;

/** Provider-neutral CAPTCHA/Turnstile boundary for abuse-prone public forms. */
@FunctionalInterface
public interface PublicFormCaptchaVerifier {
    CaptchaVerificationResult verify(PublicFormCaptchaChallenge challenge);

    /** Whether callers must collect and verify a challenge token in this environment. */
    default boolean required() {
        return true;
    }
}
