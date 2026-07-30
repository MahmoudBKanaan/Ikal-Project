package com.ikal.ops.complaint.service;

import com.ikal.ops.common.validation.DangerousHtmlDetection;
import org.springframework.util.StringUtils;

final class ComplaintReasonValidation {
    private ComplaintReasonValidation() {
    }

    static String requireReason(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("reason is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 1000
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("reason is invalid");
        }
        return normalized;
    }
}
