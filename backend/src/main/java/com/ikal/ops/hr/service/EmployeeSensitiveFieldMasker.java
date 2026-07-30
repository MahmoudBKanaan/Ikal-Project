package com.ikal.ops.hr.service;

import org.springframework.util.StringUtils;

/** Deterministic display masking for employee contact PII; never use masked values for identity. */
public final class EmployeeSensitiveFieldMasker {
    private EmployeeSensitiveFieldMasker() {
    }

    public static String maskPhone(String value) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        int digitCount = (int) normalized.codePoints().filter(EmployeeSensitiveFieldMasker::isDigit).count();
        if (digitCount <= 4) return "*".repeat(digitCount);
        int visibleFrom = digitCount - 4;
        StringBuilder masked = new StringBuilder(normalized.length());
        int digitIndex = 0;
        for (int offset = 0; offset < normalized.length(); ) {
            int codePoint = normalized.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (isDigit(codePoint)) {
                masked.appendCodePoint(digitIndex++ < visibleFrom ? '*' : codePoint);
            } else {
                masked.appendCodePoint(codePoint);
            }
        }
        return masked.toString();
    }

    public static String maskEmail(String value) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        int at = normalized.indexOf('@');
        if (at <= 0 || at == normalized.length() - 1) return "[REDACTED]";
        String local = normalized.substring(0, at);
        String visible = local.codePointCount(0, local.length()) > 1
                ? local.substring(0, local.offsetByCodePoints(0, 1)) : "";
        return visible + "***" + normalized.substring(at);
    }

    private static boolean isDigit(int codePoint) {
        return (codePoint >= '0' && codePoint <= '9')
                || (codePoint >= 0x0660 && codePoint <= 0x0669)
                || (codePoint >= 0x06F0 && codePoint <= 0x06F9);
    }
}
