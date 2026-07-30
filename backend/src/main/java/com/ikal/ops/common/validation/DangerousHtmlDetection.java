package com.ikal.ops.common.validation;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reusable dangerous HTML/script detection utility (SKB §8.7).
 *
 * <p><strong>Add reusable dangerous HTML/script detection utility.</strong>
 *
 * <p><strong>Add tests rejecting control characters and unsafe HTML where not allowed.</strong>
 * Coverage is in {@code ControlCharactersAndUnsafeHtmlRejectionTest}.
 *
 * <p>Rules from SKB:
 *
 * <ul>
 *   <li>Reject dangerous HTML/script content on plain-text fields.
 *   <li>Do not reject Arabic characters or normal bilingual punctuation.
 *   <li>This is a <strong>detection</strong> utility for untrusted plain text — not a full HTML
 *       sanitizer. Trusted CMS/rich-text fields must use {@link RichTextSanitizer}.
 * </ul>
 *
 * <p>Higher-level helpers such as {@link ArabicSafeStringUtils#containsDangerousMarkup(CharSequence)}
 * delegate here.
 */
public final class DangerousHtmlDetection {

    /**
     * Case-insensitive patterns for common XSS / injection vectors on plain-text input.
     *
     * <p>Not exhaustive against every obfuscation; intentionally blocks high-risk constructs while
     * allowing benign markup mentions (e.g. simple {@code <b>}) that are not executable vectors.
     */
    private static final Pattern DANGEROUS_MARKUP = Pattern.compile(
            "(?i)"
                    // Script tags (open/close, with optional attributes/whitespace)
                    + "(<\\s*script\\b)"
                    + "|(<\\s*/\\s*script\\s*>)"
                    // Dangerous URI schemes
                    + "|(javascript\\s*:)"
                    + "|(vbscript\\s*:)"
                    + "|(data\\s*:\\s*text\\s*/\\s*html)"
                    // Embeddable / navigable HTML sinks
                    + "|(<\\s*iframe\\b)"
                    + "|(<\\s*object\\b)"
                    + "|(<\\s*embed\\b)"
                    + "|(<\\s*link\\b)"
                    + "|(<\\s*meta\\b)"
                    + "|(<\\s*base\\b)"
                    + "|(<\\s*svg\\b)"
                    + "|(<\\s*form\\b)"
                    + "|(<\\s*style\\b)"
                    // Inline event handlers (onclick=, onerror=, …)
                    + "|(on[a-z]+\\s*=)"
                    // Classic img onerror XSS
                    + "|(<\\s*img\\b[^>]*\\bonerror\\b)");

    private DangerousHtmlDetection() {
    }

    /**
     * Returns {@code true} when {@code value} contains a known dangerous HTML/script pattern.
     * {@code null} and empty values are treated as safe ({@code false}).
     */
    public static boolean containsDangerousHtml(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        return DANGEROUS_MARKUP.matcher(value).find();
    }

    /**
     * Alias of {@link #containsDangerousHtml(CharSequence)} for callers that use “markup”
     * terminology (e.g. {@link ArabicSafeStringUtils}).
     */
    public static boolean containsDangerousMarkup(CharSequence value) {
        return containsDangerousHtml(value);
    }

    /**
     * Returns {@code true} when the value does not contain dangerous HTML/script patterns.
     * {@code null} is treated as safe.
     */
    public static boolean isSafeFromDangerousHtml(CharSequence value) {
        return !containsDangerousHtml(value);
    }

    /**
     * Returns the first matched dangerous substring, if any (for diagnostics / tests / audit
     * detail — do not echo raw user input back to clients without care).
     */
    public static Optional<String> findFirstDangerousMatch(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return Optional.empty();
        }
        Matcher matcher = DANGEROUS_MARKUP.matcher(value);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(matcher.group());
    }

    /**
     * High-level category for the first match, when recognizable.
     */
    public enum ThreatCategory {
        NONE,
        SCRIPT_TAG,
        DANGEROUS_URI_SCHEME,
        EMBEDDED_DOCUMENT,
        EVENT_HANDLER,
        OTHER
    }

    /**
     * Classifies the first dangerous match for tests and structured rejection reasons.
     */
    public static ThreatCategory classify(CharSequence value) {
        Optional<String> match = findFirstDangerousMatch(value);
        if (match.isEmpty()) {
            return ThreatCategory.NONE;
        }
        String m = match.get().toLowerCase();
        if (m.contains("javascript") || m.contains("vbscript") || m.contains("data:")) {
            return ThreatCategory.DANGEROUS_URI_SCHEME;
        }
        if (m.contains("script")) {
            return ThreatCategory.SCRIPT_TAG;
        }
        if (m.startsWith("on") || m.contains("onerror")) {
            return ThreatCategory.EVENT_HANDLER;
        }
        if (m.contains("iframe")
                || m.contains("object")
                || m.contains("embed")
                || m.contains("svg")
                || m.contains("form")
                || m.contains("style")
                || m.contains("link")
                || m.contains("meta")
                || m.contains("base")) {
            return ThreatCategory.EMBEDDED_DOCUMENT;
        }
        return ThreatCategory.OTHER;
    }

    /**
     * Exposed for architecture tests and documentation stability (pattern is intentional and
     * case-insensitive).
     */
    static Pattern dangerousMarkupPattern() {
        return DANGEROUS_MARKUP;
    }
}
