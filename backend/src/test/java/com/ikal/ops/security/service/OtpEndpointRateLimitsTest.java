package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OtpEndpointRateLimitsTest {

    @Mock private RateLimiter rateLimiter;
    private OtpEndpointRateLimits limits;

    @BeforeEach
    void setUp() {
        limits = new OtpEndpointRateLimits(
                rateLimiter, 5, Duration.ofMinutes(15), 10, Duration.ofMinutes(5));
    }

    @Test
    void mobileAndWhatsAppRequestsUseSeparatePhoneAndIpBuckets() {
        limits.mobileRequest(" 0500000000 ", " 203.0.113.10 ");
        limits.whatsAppRequest("0500000000", "203.0.113.10");

        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.mobile.request.phone"),
                org.mockito.ArgumentMatchers.eq("0500000000"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.mobile.request.ip"),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.whatsapp.request.phone"),
                org.mockito.ArgumentMatchers.eq("0500000000"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.whatsapp.request.ip"),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
    }

    @Test
    void verificationChannelsUseSeparateChallengeBuckets() {
        UUID verificationId = UUID.randomUUID();

        limits.mobileVerify(verificationId, "203.0.113.10");
        limits.whatsAppVerify(verificationId, "203.0.113.10");

        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.mobile.verify.challenge"),
                org.mockito.ArgumentMatchers.eq(verificationId.toString()),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.whatsapp.verify.challenge"),
                org.mockito.ArgumentMatchers.eq(verificationId.toString()),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.mobile.verify.ip"),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                org.mockito.ArgumentMatchers.eq("otp.whatsapp.verify.ip"),
                org.mockito.ArgumentMatchers.eq("203.0.113.10"),
                org.mockito.ArgumentMatchers.any(RateLimitPolicy.class));
    }

    @Test
    void requestAndVerificationPoliciesAreIndependentAndFailClosed() {
        limits.mobileRequest("0500000000", "203.0.113.10");
        limits.mobileVerify(UUID.randomUUID(), "203.0.113.10");
        ArgumentCaptor<RateLimitPolicy> policies = ArgumentCaptor.forClass(RateLimitPolicy.class);

        verify(rateLimiter, org.mockito.Mockito.times(4)).consume(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                policies.capture());

        RateLimitPolicy request = policies.getAllValues().get(0);
        RateLimitPolicy verification = policies.getAllValues().get(2);
        assertThat(request.maximumRequests()).isEqualTo(5);
        assertThat(request.window()).isEqualTo(Duration.ofMinutes(15));
        assertThat(verification.maximumRequests()).isEqualTo(10);
        assertThat(verification.window()).isEqualTo(Duration.ofMinutes(5));
        assertThat(policies.getAllValues())
                .allSatisfy(policy -> {
                    assertThat(policy.category()).isEqualTo(RateLimitCategory.OTP);
                    assertThat(policy.failClosed()).isTrue();
                });
    }
}
