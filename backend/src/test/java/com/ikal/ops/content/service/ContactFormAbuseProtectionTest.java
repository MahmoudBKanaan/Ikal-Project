package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.antibot.CaptchaVerificationResult;
import com.ikal.ops.common.antibot.PublicFormCaptchaChallenge;
import com.ikal.ops.common.antibot.PublicFormCaptchaVerifier;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.ratelimit.PublicFormRateLimits;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import com.ikal.ops.common.event.ApiAbuseDetectedEvent;

@Tag("unit")
class ContactFormAbuseProtectionTest {
    private final PublicFormRateLimits rateLimits = mock(PublicFormRateLimits.class);
    private final PublicFormCaptchaVerifier captcha = mock(PublicFormCaptchaVerifier.class);
    private final ContactFormAbuseProtection protection = new ContactFormAbuseProtection(rateLimits, captcha);

    @Test
    void verifiesFixedContactActionAfterConsumingRateLimit() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(org.mockito.ArgumentMatchers.any())).thenReturn(CaptchaVerificationResult.verified());

        assertThatNoException().isThrownBy(() -> protection.verify("203.0.113.10", "challenge-token"));

        ArgumentCaptor<PublicFormCaptchaChallenge> challenge =
                ArgumentCaptor.forClass(PublicFormCaptchaChallenge.class);
        var order = inOrder(rateLimits, captcha);
        order.verify(rateLimits).contact("203.0.113.10");
        order.verify(captcha).verify(challenge.capture());
        org.assertj.core.api.Assertions.assertThat(challenge.getValue().expectedAction())
                .isEqualTo(ContactFormAbuseProtection.CAPTCHA_ACTION);
    }

    @Test
    void disabledCaptchaDoesNotRequireTokenOrCallProvider() {
        when(captcha.required()).thenReturn(false);

        assertThatNoException().isThrownBy(() -> protection.verify("203.0.113.10", null));

        verify(rateLimits).contact("203.0.113.10");
        verify(captcha, never()).verify(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void honeypotSubmissionIsRejectedAfterRateLimitAndBeforeCaptchaProvider() {
        when(captcha.required()).thenReturn(true);

        assertThatThrownBy(() -> protection.verify(
                        "203.0.113.10", "private-token", "bot-filled-value"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Contact form challenge verification failed");

        verify(rateLimits).contact("203.0.113.10");
        verify(captcha, never()).required();
        verify(captcha, never()).verify(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void blankHoneypotContinuesThroughNormalVerification() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(org.mockito.ArgumentMatchers.any()))
                .thenReturn(CaptchaVerificationResult.verified());

        assertThatNoException().isThrownBy(() -> protection.verify(
                "203.0.113.10", "challenge-token", "   "));

        verify(rateLimits).contact("203.0.113.10");
        verify(captcha).verify(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void exceededContactRateLimitStopsCaptchaAndPropagatesStablePublicFormFailure() {
        doThrow(RateLimitException.publicForm())
                .when(rateLimits).contact("203.0.113.10");

        assertThatThrownBy(() -> protection.verify(
                        "203.0.113.10", "private-token", null))
                .isInstanceOfSatisfying(RateLimitException.class, exception -> {
                    org.assertj.core.api.Assertions.assertThat(exception.category())
                            .contains(RateLimitException.RateLimitCategory.PUBLIC_FORM);
                    org.assertj.core.api.Assertions.assertThat(exception.resolvedMessageKey())
                            .isEqualTo("rate_limit.public_form");
                });

        verify(captcha, never()).required();
        verify(captcha, never()).verify(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsInvalidChallenge() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(org.mockito.ArgumentMatchers.any())).thenReturn(CaptchaVerificationResult.rejected());

        assertThatThrownBy(() -> protection.verify("203.0.113.10", "bad-token"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enabledModeDoesNotAcceptProviderNotRequiredResult() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(org.mockito.ArgumentMatchers.any()))
                .thenReturn(CaptchaVerificationResult.notRequired());

        assertThatThrownBy(() -> protection.verify("203.0.113.10", "token"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void failsClosedWhenProviderIsUnavailable() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(org.mockito.ArgumentMatchers.any()))
                .thenReturn(CaptchaVerificationResult.providerUnavailable());

        assertThatThrownBy(() -> protection.verify("203.0.113.10", "token"))
                .isInstanceOf(IntegrationException.class);
    }

    @Test
    void missingTokenIsRejectedBeforeProviderCallWhenEnabled() {
        when(captcha.required()).thenReturn(true);

        assertThatThrownBy(() -> protection.verify("203.0.113.10", null))
                .isInstanceOf(IllegalArgumentException.class);
        verify(captcha, never()).verify(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectedCaptchaPublishesSafeApiAbuseSignal() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        ContactFormAbuseProtection publishingProtection =
                new ContactFormAbuseProtection(rateLimits, captcha, publisher);
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(org.mockito.ArgumentMatchers.any()))
                .thenReturn(CaptchaVerificationResult.rejected());

        assertThatThrownBy(() -> publishingProtection.verify("203.0.113.10", "private-token"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(publisher).publishEvent(new ApiAbuseDetectedEvent(
                ApiAbuseDetectedEvent.Type.CAPTCHA_REJECTED));
    }
}
