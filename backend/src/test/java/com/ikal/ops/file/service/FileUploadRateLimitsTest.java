package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FileUploadRateLimitsTest {

    @Mock private RateLimiter rateLimiter;
    private FileUploadRateLimits limits;

    @BeforeEach
    void setUp() {
        limits = new FileUploadRateLimits(
                rateLimiter,
                3, Duration.ofHours(1),
                8, Duration.ofMinutes(30),
                25, Duration.ofMinutes(10),
                6, Duration.ofHours(2));
    }

    @Test
    void publicApplicantCvHasIndependentIpBucket() {
        limits.applicantCv(" 203.0.113.10 ");

        verify(rateLimiter).consume(
                eq("file-upload.applicant-cv.ip"),
                eq("203.0.113.10"),
                any(RateLimitPolicy.class));
    }

    @Test
    void authenticatedUploadClassesUseSeparateActorAndIpBuckets() {
        limits.customerAttachment("customer-1", "203.0.113.10");
        limits.contentImage("admin-1", "203.0.113.10");
        limits.sensitiveDocument("hr-1", "203.0.113.10");

        verify(rateLimiter).consume(
                eq("file-upload.customer-attachment.actor"), eq("customer-1"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("file-upload.content-image.actor"), eq("admin-1"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("file-upload.sensitive-document.actor"), eq("hr-1"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("file-upload.customer-attachment.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("file-upload.content-image.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
        verify(rateLimiter).consume(
                eq("file-upload.sensitive-document.ip"), eq("203.0.113.10"), any(RateLimitPolicy.class));
    }

    @Test
    void everyUploadClassUsesIndependentFailClosedFileUploadPolicy() {
        limits.applicantCv("203.0.113.10");
        limits.customerAttachment("customer-1", "203.0.113.10");
        limits.contentImage("admin-1", "203.0.113.10");
        limits.sensitiveDocument("hr-1", "203.0.113.10");
        ArgumentCaptor<RateLimitPolicy> policies = ArgumentCaptor.forClass(RateLimitPolicy.class);

        verify(rateLimiter, org.mockito.Mockito.times(7)).consume(any(), any(), policies.capture());

        assertThat(policies.getAllValues())
                .allSatisfy(policy -> {
                    assertThat(policy.category()).isEqualTo(RateLimitCategory.FILE_UPLOAD);
                    assertThat(policy.failClosed()).isTrue();
                });
        assertThat(policies.getAllValues())
                .extracting(RateLimitPolicy::maximumRequests)
                .containsExactly(3, 8, 8, 25, 25, 6, 6);
        assertThat(policies.getAllValues().get(0).window()).isEqualTo(Duration.ofHours(1));
        assertThat(policies.getAllValues().get(1).window()).isEqualTo(Duration.ofMinutes(30));
        assertThat(policies.getAllValues().get(3).window()).isEqualTo(Duration.ofMinutes(10));
        assertThat(policies.getAllValues().get(5).window()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void rejectsMissingSubjectsBeforeConsumingAnyBucket() {
        assertThatThrownBy(() -> limits.applicantCv(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> limits.customerAttachment(" ", "203.0.113.10"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> limits.sensitiveDocument("actor", " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
