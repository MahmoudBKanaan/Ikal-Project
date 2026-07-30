package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.antibot.CaptchaVerificationResult;
import com.ikal.ops.common.antibot.PublicFormCaptchaChallenge;
import com.ikal.ops.common.antibot.PublicFormCaptchaVerifier;
import com.ikal.ops.common.event.ApiAbuseDetectedEvent;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.ratelimit.PublicFormRateLimits;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

@Tag("unit")
class JobApplicationAbuseProtectionTest {
    private final PublicFormRateLimits rateLimits = mock(PublicFormRateLimits.class);
    private final PublicFormCaptchaVerifier captcha = mock(PublicFormCaptchaVerifier.class);
    private final JobApplicationAbuseProtection protection =
            new JobApplicationAbuseProtection(rateLimits, captcha);

    @Test
    void rateLimitsThenVerifiesFixedJobApplicationAction() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(any())).thenReturn(CaptchaVerificationResult.verified());

        assertThatNoException().isThrownBy(() -> protection.verify("203.0.113.20", "challenge-token"));

        ArgumentCaptor<PublicFormCaptchaChallenge> challenge =
                ArgumentCaptor.forClass(PublicFormCaptchaChallenge.class);
        var order = inOrder(rateLimits, captcha);
        order.verify(rateLimits).jobApplication("203.0.113.20");
        order.verify(captcha).verify(challenge.capture());
        assertThat(challenge.getValue().expectedAction())
                .isEqualTo(JobApplicationAbuseProtection.CAPTCHA_ACTION);
        assertThat(challenge.getValue().clientIp()).isEqualTo("203.0.113.20");
    }

    @Test
    void disabledCaptchaAllowsMissingTokenWithoutProviderCall() {
        when(captcha.required()).thenReturn(false);

        assertThatNoException().isThrownBy(() -> protection.verify("203.0.113.20", null));

        verify(rateLimits).jobApplication("203.0.113.20");
        verify(captcha, never()).verify(any());
    }

    @Test
    void enabledCaptchaRejectsMissingInvalidAndNotRequiredResults() {
        when(captcha.required()).thenReturn(true);
        assertThatThrownBy(() -> protection.verify("203.0.113.20", null))
                .isInstanceOf(IllegalArgumentException.class);

        when(captcha.verify(any())).thenReturn(CaptchaVerificationResult.rejected());
        assertThatThrownBy(() -> protection.verify("203.0.113.20", "bad-token"))
                .isInstanceOf(IllegalArgumentException.class);

        when(captcha.verify(any())).thenReturn(CaptchaVerificationResult.notRequired());
        assertThatThrownBy(() -> protection.verify("203.0.113.20", "token"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enabledCaptchaFailsClosedWhenProviderUnavailable() {
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(any())).thenReturn(CaptchaVerificationResult.providerUnavailable());

        assertThatThrownBy(() -> protection.verify("203.0.113.20", "token"))
                .isInstanceOf(IntegrationException.class);
    }

    @Test
    void exceededRateLimitStopsCaptchaAndReturnsStablePublicFormCategory() {
        doThrow(RateLimitException.publicForm())
                .when(rateLimits).jobApplication("203.0.113.20");

        assertThatThrownBy(() -> protection.verify("203.0.113.20", "private-token"))
                .isInstanceOfSatisfying(RateLimitException.class, exception -> {
                    assertThat(exception.category())
                            .contains(RateLimitException.RateLimitCategory.PUBLIC_FORM);
                    assertThat(exception.resolvedMessageKey())
                            .isEqualTo("rate_limit.public_form");
                });

        verify(captcha, never()).required();
        verify(captcha, never()).verify(any());
    }

    @Test
    void rejectedCaptchaPublishesSafeAbuseSignalWithoutTokenOrClientIp() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        JobApplicationAbuseProtection publishingProtection =
                new JobApplicationAbuseProtection(rateLimits, captcha, publisher);
        when(captcha.required()).thenReturn(true);
        when(captcha.verify(any())).thenReturn(CaptchaVerificationResult.rejected());

        assertThatThrownBy(() ->
                        publishingProtection.verify("203.0.113.20", "private-token"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Job application challenge verification failed");

        ArgumentCaptor<ApiAbuseDetectedEvent> event =
                ArgumentCaptor.forClass(ApiAbuseDetectedEvent.class);
        verify(publisher).publishEvent(event.capture());
        assertThat(event.getValue().type())
                .isEqualTo(ApiAbuseDetectedEvent.Type.CAPTCHA_REJECTED);
        assertThat(event.getValue().toString())
                .doesNotContain("private-token", "203.0.113.20");
    }
}
