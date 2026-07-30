package com.ikal.ops.recruitment.service;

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

/** Mandatory pre-submission boundary for the SKB public job-application form. */
@Service
public class JobApplicationAbuseProtection {
    public static final String CAPTCHA_ACTION = "job_application.submit";

    private final PublicFormRateLimits rateLimits;
    private final PublicFormCaptchaVerifier captchaVerifier;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public JobApplicationAbuseProtection(
            PublicFormRateLimits rateLimits,
            PublicFormCaptchaVerifier captchaVerifier,
            ApplicationEventPublisher eventPublisher) {
        this.rateLimits = Objects.requireNonNull(rateLimits, "rateLimits is required");
        this.captchaVerifier = Objects.requireNonNull(captchaVerifier, "captchaVerifier is required");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
    }

    public JobApplicationAbuseProtection(
            PublicFormRateLimits rateLimits, PublicFormCaptchaVerifier captchaVerifier) {
        this(rateLimits, captchaVerifier, event -> { });
    }

    /** Invoke before validating, uploading a CV, or persisting an application. */
    public void verify(String clientIp, String captchaToken) {
        rateLimits.jobApplication(clientIp);
        if (!captchaVerifier.required()) return;

        CaptchaVerificationResult result = captchaVerifier.verify(
                new PublicFormCaptchaChallenge(captchaToken, CAPTCHA_ACTION, clientIp));
        if (result.status() == CaptchaVerificationResult.Status.VERIFIED) return;
        if (result.status() == CaptchaVerificationResult.Status.PROVIDER_UNAVAILABLE) {
            throw IntegrationException.providerUnavailable();
        }
        eventPublisher.publishEvent(new ApiAbuseDetectedEvent(ApiAbuseDetectedEvent.Type.CAPTCHA_REJECTED));
        throw new IllegalArgumentException("Job application challenge verification failed");
    }
}
