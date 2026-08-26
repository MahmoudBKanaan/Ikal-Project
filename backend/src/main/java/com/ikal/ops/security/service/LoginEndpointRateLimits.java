package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Separate fail-closed endpoint limits for password and OAuth login channels. */
@Service
public class LoginEndpointRateLimits {

    private final RateLimiter rateLimiter;
    private final RateLimitPolicy internalPolicy;
    private final RateLimitPolicy customerPolicy;
    private final RateLimitPolicy googlePolicy;
    private final RateLimitPolicy applePolicy;

    public LoginEndpointRateLimits(
            RateLimiter rateLimiter,
            @Value("${ikal.rate-limit.login.internal.maximum-requests:10}") int internalMaximum,
            @Value("${ikal.rate-limit.login.internal.window:PT15M}") Duration internalWindow,
            @Value("${ikal.rate-limit.login.customer.maximum-requests:15}") int customerMaximum,
            @Value("${ikal.rate-limit.login.customer.window:PT15M}") Duration customerWindow,
            @Value("${ikal.rate-limit.login.google.maximum-requests:20}") int googleMaximum,
            @Value("${ikal.rate-limit.login.google.window:PT15M}") Duration googleWindow,
            @Value("${ikal.rate-limit.login.apple.maximum-requests:20}") int appleMaximum,
            @Value("${ikal.rate-limit.login.apple.window:PT15M}") Duration appleWindow) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter is required");
        this.internalPolicy = policy(internalMaximum, internalWindow);
        this.customerPolicy = policy(customerMaximum, customerWindow);
        this.googlePolicy = policy(googleMaximum, googleWindow);
        this.applePolicy = policy(appleMaximum, appleWindow);
    }

    public void internalLogin(String email, String clientIp) {
        consumePasswordLogin("login.internal", "email", email, clientIp, internalPolicy);
    }

    public void customerLogin(String identifier, String clientIp) {
        consumePasswordLogin("login.customer", "identifier", identifier, clientIp, customerPolicy);
    }

    public void googleLogin(String clientIp) {
        consumeIp("login.google.ip", clientIp, googlePolicy);
    }

    public void appleLogin(String clientIp) {
        consumeIp("login.apple.ip", clientIp, applePolicy);
    }

    public void biometricLogin(String deviceId, String clientIp) {
        consumePasswordLogin("login.biometric", "device", deviceId, clientIp, customerPolicy);
    }

    private void consumePasswordLogin(
            String namespace,
            String identifierDimension,
            String identifier,
            String clientIp,
            RateLimitPolicy policy) {
        String normalizedIdentifier = required(identifier, "identifier").toLowerCase(Locale.ROOT);
        String resolvedIp = required(clientIp, "clientIp");
        rateLimiter.consume(namespace + "." + identifierDimension, normalizedIdentifier, policy);
        rateLimiter.consume(namespace + ".ip", resolvedIp, policy);
    }

    private void consumeIp(String namespace, String clientIp, RateLimitPolicy policy) {
        rateLimiter.consume(namespace, required(clientIp, "clientIp"), policy);
    }

    private static RateLimitPolicy policy(int maximum, Duration window) {
        return new RateLimitPolicy(maximum, window, RateLimitCategory.LOGIN, true);
    }

    private static String required(String value, String field) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
