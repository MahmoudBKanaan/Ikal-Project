package com.ikal.ops.content.service;

import com.ikal.ops.common.event.ApiAbuseDetectedEvent;
import com.ikal.ops.common.antibot.CaptchaVerificationResult;
import com.ikal.ops.common.antibot.PublicFormCaptchaChallenge;
import com.ikal.ops.common.antibot.PublicFormCaptchaVerifier;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.ratelimit.PublicFormRateLimits;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.util.StringUtils;

/** Mandatory pre-submission boundary for the SKB public contact form. */
@Service
public class ContactFormAbuseProtection {
    public static final String CAPTCHA_ACTION = "contact.submit";

    private final PublicFormRateLimits rateLimits;
    private final PublicFormCaptchaVerifier captchaVerifier;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public ContactFormAbuseProtection(
            PublicFormRateLimits rateLimits,
            PublicFormCaptchaVerifier captchaVerifier,
            ApplicationEventPublisher eventPublisher) {
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
        this.captchaVerifier = Objects.requireNonNull(captchaVerifier, "captchaVerifier is required");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
    }

    public ContactFormAbuseProtection(
            PublicFormRateLimits rateLimits, PublicFormCaptchaVerifier captchaVerifier) {
        this(rateLimits, captchaVerifier, event -> { });
    }

    /** Invoke before validating or persisting contact-form content. */
    public void verify(String clientIp, String captchaToken) {
        verify(clientIp, captchaToken, null);
    }

    /**
     * Verifies an anonymous contact submission. The honeypot value must be omitted or blank and
     * must never be persisted or logged.
     */
    public void verify(String clientIp, String captchaToken, String honeypot) {
        // Protect the provider itself from request floods before making any external call.
        rateLimits.contact(clientIp);
        if (StringUtils.hasText(honeypot)) {
            throw new IllegalArgumentException("Contact form challenge verification failed");
        }
        if (!captchaVerifier.required()) return;

        CaptchaVerificationResult result = captchaVerifier.verify(
                new PublicFormCaptchaChallenge(captchaToken, CAPTCHA_ACTION, clientIp));
        if (result.status() == CaptchaVerificationResult.Status.VERIFIED) return;
        if (result.status() == CaptchaVerificationResult.Status.PROVIDER_UNAVAILABLE) {
            throw IntegrationException.providerUnavailable();
        }
        eventPublisher.publishEvent(new ApiAbuseDetectedEvent(ApiAbuseDetectedEvent.Type.CAPTCHA_REJECTED));
        // GlobalExceptionHandler maps this to a catalog-only request.invalid response.
        throw new IllegalArgumentException("Contact form challenge verification failed");
    }
}
