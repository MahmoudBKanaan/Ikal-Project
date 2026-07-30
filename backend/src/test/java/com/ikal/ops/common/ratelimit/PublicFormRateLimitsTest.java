package com.ikal.ops.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PublicFormRateLimitsTest {

    @Mock private RateLimiter rateLimiter;
    private PublicFormRateLimits limits;

    @BeforeEach
    void setUp() {
        limits = new PublicFormRateLimits(
                rateLimiter,
                5, Duration.ofHours(1),
                3, Duration.ofHours(2),
                10, Duration.ofMinutes(30),
                4, Duration.ofMinutes(10));
    }

    @Test
    void anonymousFormsHaveSeparateIpBuckets() {
        limits.contact(" 203.0.113.10 ");
        limits.jobApplication("203.0.113.10");

        verify(rateLimiter).consume(
                eq("public-form.contact.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("public-form.job-application.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
    }

    @Test
    void customerFormsUseSeparateCustomerAndIpBuckets() {
        limits.complaint(" customer-123 ", " 203.0.113.10 ");
        limits.rating("customer-123", "203.0.113.10");

        verify(rateLimiter).consume(
                eq("public-form.complaint.customer"), eq("customer-123"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("public-form.complaint.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("public-form.rating.customer"), eq("customer-123"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("public-form.rating.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
    }

    @Test
    void eachFormUsesItsIndependentFailClosedPublicFormPolicy() {
        limits.contact("203.0.113.10");
        limits.jobApplication("203.0.113.10");
        limits.complaint("customer-123", "203.0.113.10");
        limits.rating("customer-123", "203.0.113.10");
        ArgumentCaptor<RateLimitPolicy> captor = ArgumentCaptor.forClass(RateLimitPolicy.class);

        verify(rateLimiter, org.mockito.Mockito.times(6)).consume(any(), any(), captor.capture());

        assertThat(captor.getAllValues())
                .allSatisfy(policy -> {
                    assertThat(policy.category()).isEqualTo(RateLimitCategory.PUBLIC_FORM);
                    assertThat(policy.failClosed()).isTrue();
                });
        assertThat(captor.getAllValues())
                .extracting(RateLimitPolicy::maximumRequests)
                .containsExactly(5, 3, 10, 10, 4, 4);
        assertThat(captor.getAllValues().get(0).window()).isEqualTo(Duration.ofHours(1));
        assertThat(captor.getAllValues().get(1).window()).isEqualTo(Duration.ofHours(2));
        assertThat(captor.getAllValues().get(2).window()).isEqualTo(Duration.ofMinutes(30));
        assertThat(captor.getAllValues().get(4).window()).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    void rejectsMissingClientOrCustomerSubjectsBeforeCallingLimiter() {
        assertThatThrownBy(() -> limits.contact(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> limits.complaint(" ", "203.0.113.10"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> limits.rating("customer-123", " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
