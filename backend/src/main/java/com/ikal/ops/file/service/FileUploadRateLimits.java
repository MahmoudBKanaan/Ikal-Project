package com.ikal.ops.file.service;

import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.ratelimit.RateLimitPolicy;
import com.ikal.ops.common.ratelimit.RateLimiter;
import java.time.Duration;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Separate fail-closed limits for SKB file-upload classes; download traffic is not included. */
@Service
public class FileUploadRateLimits {

    private final RateLimiter rateLimiter;
    private final RateLimitPolicy applicantCvPolicy;
    private final RateLimitPolicy customerAttachmentPolicy;
    private final RateLimitPolicy contentImagePolicy;
    private final RateLimitPolicy sensitiveDocumentPolicy;

    public FileUploadRateLimits(
            RateLimiter rateLimiter,
            @Value("${ikal.rate-limit.file-upload.applicant-cv.maximum-requests:3}") int applicantCvMaximum,
            @Value("${ikal.rate-limit.file-upload.applicant-cv.window:PT1H}") Duration applicantCvWindow,
            @Value("${ikal.rate-limit.file-upload.customer-attachment.maximum-requests:10}") int customerMaximum,
            @Value("${ikal.rate-limit.file-upload.customer-attachment.window:PT1H}") Duration customerWindow,
            @Value("${ikal.rate-limit.file-upload.content-image.maximum-requests:30}") int contentMaximum,
            @Value("${ikal.rate-limit.file-upload.content-image.window:PT1H}") Duration contentWindow,
            @Value("${ikal.rate-limit.file-upload.sensitive-document.maximum-requests:10}") int documentMaximum,
            @Value("${ikal.rate-limit.file-upload.sensitive-document.window:PT1H}") Duration documentWindow) {
        this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter is required");
        this.applicantCvPolicy = policy(applicantCvMaximum, applicantCvWindow);
        this.customerAttachmentPolicy = policy(customerMaximum, customerWindow);
        this.contentImagePolicy = policy(contentMaximum, contentWindow);
        this.sensitiveDocumentPolicy = policy(documentMaximum, documentWindow);
    }

    /** Public applicant upload; limited by IP because login is optional under the SKB. */
    public void applicantCv(String clientIp) {
        rateLimiter.consume("file-upload.applicant-cv.ip", required(clientIp, "clientIp"), applicantCvPolicy);
    }

    public void customerAttachment(String customerSubject, String clientIp) {
        consumeAuthenticated("file-upload.customer-attachment", customerSubject, clientIp, customerAttachmentPolicy);
    }

    public void contentImage(String actorSubject, String clientIp) {
        consumeAuthenticated("file-upload.content-image", actorSubject, clientIp, contentImagePolicy);
    }

    /** Covers CV administration, employee documents, and legal-entity certificates. */
    public void sensitiveDocument(String actorSubject, String clientIp) {
        consumeAuthenticated("file-upload.sensitive-document", actorSubject, clientIp, sensitiveDocumentPolicy);
    }

    private void consumeAuthenticated(
            String namespace, String actorSubject, String clientIp, RateLimitPolicy policy) {
        String resolvedActor = required(actorSubject, "actorSubject");
        String resolvedIp = required(clientIp, "clientIp");
        rateLimiter.consume(namespace + ".actor", resolvedActor, policy);
        rateLimiter.consume(namespace + ".ip", resolvedIp, policy);
    }

    private static RateLimitPolicy policy(int maximum, Duration window) {
        return new RateLimitPolicy(maximum, window, RateLimitCategory.FILE_UPLOAD, true);
    }

    private static String required(String value, String field) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
