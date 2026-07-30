package com.ikal.ops.file.domain;

import org.springframework.util.StringUtils;

/** Sanitizes uploaded filenames while preserving Arabic and other Unicode display text. */
public final class UploadFilenameSanitizer {
    private UploadFilenameSanitizer() {
    }

    public static String sanitizeOriginal(String value) {
        return sanitize(value, "originalFilename", false);
    }

    public static String sanitizeDisplay(String value) {
        return sanitize(value, "safeDisplayFilename", true);
    }

    private static String sanitize(String value, String field, boolean rejectDotNames) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        StringBuilder sanitized = new StringBuilder(value.length());
        value.chars()
                .filter(character -> character != '/' && character != '\\')
                .filter(character -> !Character.isISOControl(character))
                .forEach(sanitized::appendCodePoint);
        String filename = sanitized.toString().trim();
        if (!StringUtils.hasText(filename)) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (rejectDotNames && (filename.equals(".") || filename.equals(".."))) {
            throw new IllegalArgumentException("safeDisplayFilename is invalid");
        }
        if (filename.length() > 255) {
            throw new IllegalArgumentException("value exceeds maximum length 255");
        }
        return filename;
    }
}
