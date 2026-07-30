package com.ikal.ops.common.antibot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PublicFormCaptchaTest {
    @Test
    void challengeNormalizesSafeFieldsAndNeverPrintsToken() {
        PublicFormCaptchaChallenge challenge =
                new PublicFormCaptchaChallenge(" secret-turnstile-token ", "contact.submit", " 203.0.113.10 ");

        assertThat(challenge.token()).isEqualTo("secret-turnstile-token");
        assertThat(challenge.expectedAction()).isEqualTo("contact.submit");
        assertThat(challenge.clientIp()).isEqualTo("203.0.113.10");
        assertThat(challenge.toString()).doesNotContain("secret-turnstile-token").contains("[REDACTED]");
    }

    @Test
    void challengeRejectsMissingOversizedAndInvalidValues() {
        assertThatThrownBy(() -> new PublicFormCaptchaChallenge(" ", "contact.submit", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PublicFormCaptchaChallenge("x".repeat(4097), "contact.submit", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PublicFormCaptchaChallenge("token", "Contact Submit", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PublicFormCaptchaChallenge("token", "contact.submit", "x".repeat(46)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fallbackIsOptionalOnlyWhenExplicitlyDisabledAndFailsClosedWhenEnabled() {
        PublicFormCaptchaChallenge challenge = new PublicFormCaptchaChallenge("token", "contact.submit", null);
        PublicFormCaptchaConfiguration configuration = new PublicFormCaptchaConfiguration();

        assertThat(configuration.publicFormCaptchaVerifier(false).required()).isFalse();
        assertThat(configuration.publicFormCaptchaVerifier(false).verify(challenge))
                .isEqualTo(CaptchaVerificationResult.notRequired());
        assertThat(configuration.publicFormCaptchaVerifier(true).required()).isTrue();
        assertThat(configuration.publicFormCaptchaVerifier(true).verify(challenge))
                .isEqualTo(CaptchaVerificationResult.providerUnavailable());
    }

    @Test
    void resultCannotRepresentAcceptedProviderFailure() {
        assertThatThrownBy(() -> new CaptchaVerificationResult(
                        true, CaptchaVerificationResult.Status.PROVIDER_UNAVAILABLE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
