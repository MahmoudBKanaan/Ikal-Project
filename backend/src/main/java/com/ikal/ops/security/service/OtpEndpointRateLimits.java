package com.ikal.ops.security.service;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Separate fail-closed rate-limit policies for OTP issuance and verification endpoints. */
@Service
public class OtpEndpointRateLimits {

    private final RateLimiter rateLimiter;
    private final RateLimitPolicy requestPolicy;
    private final RateLimitPolicy verificationPolicy;

    public OtpEndpointRateLimits(
            RateLimiter rateLimiter,
            @Value("${ikal.rate-limit.otp.request.maximum-requests:5}") int requestMaximum,
            @Value("${ikal.rate-limit.otp.request.window:PT15M}") Duration requestWindow,
            @Value("${ikal.rate-limit.otp.verify.maximum-requests:10}") int verificationMaximum,
            @Value("${ikal.rate-limit.otp.verify.window:PT15M}") Duration verificationWindow) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter is required");
        this.requestPolicy = new RateLimitPolicy(
                requestMaximum, requestWindow, RateLimitCategory.OTP, true);
        this.verificationPolicy = new RateLimitPolicy(
                verificationMaximum, verificationWindow, RateLimitCategory.OTP, true);
    }

    public void mobileRequest(String phone, String clientIp) {
        consumeRequest("otp.mobile.request", phone, clientIp);
    }

    public void whatsAppRequest(String phone, String clientIp) {
        consumeRequest("otp.whatsapp.request", phone, clientIp);
    }

    public void mobileVerify(UUID verificationId, String clientIp) {
        consumeVerification("otp.mobile.verify", verificationId, clientIp);
    }

    public void whatsAppVerify(UUID verificationId, String clientIp) {
        consumeVerification("otp.whatsapp.verify", verificationId, clientIp);
    }

    private void consumeRequest(String namespace, String phone, String clientIp) {
        if (!StringUtils.hasText(phone)) throw new IllegalArgumentException("phone is required");
        if (!StringUtils.hasText(clientIp)) throw new IllegalArgumentException("clientIp is required");
        rateLimiter.consume(namespace + ".phone", phone.trim(), requestPolicy);
        rateLimiter.consume(namespace + ".ip", clientIp.trim(), requestPolicy);
    }

    private void consumeVerification(String namespace, UUID verificationId, String clientIp) {
        rateLimiter.consume(
                namespace + ".challenge",
                Objects.requireNonNull(verificationId, "verificationId is required").toString(),
                verificationPolicy);
        if (!StringUtils.hasText(clientIp)) throw new IllegalArgumentException("clientIp is required");
        rateLimiter.consume(namespace + ".ip", clientIp.trim(), verificationPolicy);
    }
}
