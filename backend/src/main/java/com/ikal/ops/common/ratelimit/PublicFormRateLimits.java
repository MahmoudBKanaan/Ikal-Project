package com.ikal.ops.common.ratelimit;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import java.time.Duration;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Separate fail-closed policies for SKB public submission forms.
 *
 * <p>Anonymous forms use a client-IP subject. Customer forms consume both authenticated/customer
 * identity and IP buckets so rotating either value alone cannot bypass the policy.
 */
@Service
public class PublicFormRateLimits {

    private final RateLimiter rateLimiter;
    private final RateLimitPolicy contactPolicy;
    private final RateLimitPolicy jobApplicationPolicy;
    private final RateLimitPolicy complaintPolicy;
    private final RateLimitPolicy ratingPolicy;

    public PublicFormRateLimits(
            RateLimiter rateLimiter,
            @Value("${ikal.rate-limit.public-form.contact.maximum-requests:5}") int contactMaximum,
            @Value("${ikal.rate-limit.public-form.contact.window:PT1H}") Duration contactWindow,
            @Value("${ikal.rate-limit.public-form.job-application.maximum-requests:3}") int jobMaximum,
            @Value("${ikal.rate-limit.public-form.job-application.window:PT1H}") Duration jobWindow,
            @Value("${ikal.rate-limit.public-form.complaint.maximum-requests:10}") int complaintMaximum,
            @Value("${ikal.rate-limit.public-form.complaint.window:PT1H}") Duration complaintWindow,
            @Value("${ikal.rate-limit.public-form.rating.maximum-requests:10}") int ratingMaximum,
            @Value("${ikal.rate-limit.public-form.rating.window:PT1H}") Duration ratingWindow) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter is required");
        this.contactPolicy = policy(contactMaximum, contactWindow);
        this.jobApplicationPolicy = policy(jobMaximum, jobWindow);
        this.complaintPolicy = policy(complaintMaximum, complaintWindow);
        this.ratingPolicy = policy(ratingMaximum, ratingWindow);
    }

    public void contact(String clientIp) {
        consumeAnonymous("public-form.contact", clientIp, contactPolicy);
    }

    public void jobApplication(String clientIp) {
        consumeAnonymous("public-form.job-application", clientIp, jobApplicationPolicy);
    }

    public void complaint(String customerSubject, String clientIp) {
        consumeCustomer("public-form.complaint", customerSubject, clientIp, complaintPolicy);
    }

    public void rating(String customerSubject, String clientIp) {
        consumeCustomer("public-form.rating", customerSubject, clientIp, ratingPolicy);
    }

    private void consumeAnonymous(String namespace, String clientIp, RateLimitPolicy policy) {
        rateLimiter.consume(namespace + ".ip", required(clientIp, "clientIp"), policy);
    }

    private void consumeCustomer(
            String namespace, String customerSubject, String clientIp, RateLimitPolicy policy) {
        String resolvedCustomer = required(customerSubject, "customerSubject");
        String resolvedIp = required(clientIp, "clientIp");
        rateLimiter.consume(namespace + ".customer", resolvedCustomer, policy);
        rateLimiter.consume(namespace + ".ip", resolvedIp, policy);
    }

    private static RateLimitPolicy policy(int maximumRequests, Duration window) {
        return new RateLimitPolicy(maximumRequests, window, RateLimitCategory.PUBLIC_FORM, true);
    }

    private static String required(String value, String field) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
