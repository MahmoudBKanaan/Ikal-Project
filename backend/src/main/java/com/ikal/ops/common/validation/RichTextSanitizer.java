package com.ikal.ops.common.validation;

import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;

/**
 * Reusable rich-text sanitizer for trusted CMS fields (SKB §8.7, §23.2).
 *
 * <p><strong>Add reusable rich-text sanitizer for trusted CMS fields.</strong>
 *
 * <p>Rules from SKB:
 *
 * <ul>
 *   <li>Reject dangerous HTML/script content unless the field is trusted rich text
 *       <strong>and sanitized</strong>.
 *   <li>Content blocks and similar CMS fields may contain allowlisted HTML after sanitization.
 *   <li>Plain-text fields must not use this sanitizer as a substitute for rejection — use {@link
 *       DangerousHtmlDetection} and reject unsafe input instead.
 *   <li>Arabic and English text in allowed tags must be preserved (UTF-8 / code points unchanged).
 * </ul>
 *
 * <p>Implementation uses the OWASP Java HTML Sanitizer with strict allowlists. Scripts, event
 * handlers, forms, iframes, and dangerous URI schemes are removed.
 */
public final class RichTextSanitizer {

    /**
     * Sanitization profiles for different CMS / content surfaces.
     */
    public enum Profile {
        /**
         * Default for public CMS content blocks, legal document bodies, FAQ answers: formatting,
         * blocks, links, images, and tables. No stylesheets, forms, or embeds.
         */
        CMS,

        /**
         * Minimal formatting only (inline emphasis + simple blocks). No links or images.
         */
        BASIC,

        /**
         * Formatting, blocks, and safe http(s)/mailto links. No images or tables.
         */
        LINKS
    }

    private static final PolicyFactory CMS_POLICY = buildCmsPolicy();
    private static final PolicyFactory BASIC_POLICY = buildBasicPolicy();
    private static final PolicyFactory LINKS_POLICY = buildLinksPolicy();
    private static final PolicyFactory PLAIN_TEXT_POLICY = new HtmlPolicyBuilder().toFactory();

    private RichTextSanitizer() {
    }

    /**
     * Sanitizes HTML using the default {@link Profile#CMS} policy.
     *
     * @return {@code null} if {@code html} is null; otherwise sanitized HTML (may be empty)
     */
    public static String sanitize(String html) {
        return sanitize(html, Profile.CMS);
    }

    /**
     * Sanitizes HTML using the given profile allowlist.
     *
     * @return {@code null} if {@code html} is null; otherwise sanitized HTML (may be empty)
     */
    public static String sanitize(String html, Profile profile) {
        if (html == null) {
            return null;
        }
        if (html.isEmpty()) {
            return html;
        }
        PolicyFactory policy = policyFor(profile);
        return policy.sanitize(html);
    }

    /**
     * Convenience for CMS content blocks ({@link Profile#CMS}).
     */
    public static String sanitizeCmsHtml(String html) {
        return sanitize(html, Profile.CMS);
    }

    /**
     * Strips all HTML tags and returns plain text (entities decoded by the sanitizer). Useful when
     * exporting or indexing CMS content as plain text.
     *
     * @return {@code null} if {@code html} is null
     */
    public static String toPlainText(String html) {
        if (html == null) {
            return null;
        }
        if (html.isEmpty()) {
            return html;
        }
        return PLAIN_TEXT_POLICY.sanitize(html);
    }

    /**
     * Returns {@code true} when the value appears to contain HTML markup that should go through
     * {@link #sanitize(String)} before storage/display as rich text.
     *
     * <p>Heuristic only — always sanitize CMS HTML at the service boundary regardless.
     */
    public static boolean looksLikeHtml(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        String s = value.toString();
        int open = s.indexOf('<');
        if (open < 0) {
            return false;
        }
        int close = s.indexOf('>', open + 1);
        return close > open;
    }

    private static PolicyFactory policyFor(Profile profile) {
        if (profile == null) {
            return CMS_POLICY;
        }
        return switch (profile) {
            case CMS -> CMS_POLICY;
            case BASIC -> BASIC_POLICY;
            case LINKS -> LINKS_POLICY;
        };
    }

    private static PolicyFactory buildCmsPolicy() {
        // Formatting + blocks + links + images + tables. Explicitly omit STYLES (CSS injection risk).
        return Sanitizers.FORMATTING
                .and(Sanitizers.BLOCKS)
                .and(Sanitizers.LINKS)
                .and(Sanitizers.IMAGES)
                .and(Sanitizers.TABLES)
                .and(listAndDefinitionPolicy());
    }

    private static PolicyFactory buildBasicPolicy() {
        return Sanitizers.FORMATTING.and(Sanitizers.BLOCKS);
    }

    private static PolicyFactory buildLinksPolicy() {
        return Sanitizers.FORMATTING.and(Sanitizers.BLOCKS).and(Sanitizers.LINKS);
    }

    /**
     * Common list tags used in CMS FAQ / about content.
     */
    private static PolicyFactory listAndDefinitionPolicy() {
        return new HtmlPolicyBuilder()
                .allowElements("ul", "ol", "li", "dl", "dt", "dd")
                .toFactory();
    }
}
