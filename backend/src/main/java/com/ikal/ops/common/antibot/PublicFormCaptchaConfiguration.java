package com.ikal.ops.common.antibot;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the safe fallback until a Turnstile or CAPTCHA provider adapter is installed. */
@Configuration(proxyBeanMethods = false)
public class PublicFormCaptchaConfiguration {
    @Bean
    @ConditionalOnMissingBean(PublicFormCaptchaVerifier.class)
    PublicFormCaptchaVerifier publicFormCaptchaVerifier(
            @Value("${ikal.security.public-form-captcha.enabled:false}") boolean enabled) {
        // Enabling protection without a provider must never silently bypass the challenge.
        if (enabled) {
            return challenge -> CaptchaVerificationResult.providerUnavailable();
        }
        return new PublicFormCaptchaVerifier() {
            @Override
            public CaptchaVerificationResult verify(PublicFormCaptchaChallenge challenge) {
                return CaptchaVerificationResult.notRequired();
            }

            @Override
            public boolean required() {
                return false;
            }
        };
    }
}
