package com.ikal.ops.common.validation;

/**
 * Reusable whitespace normalization utility (SKB §8.7).
 *
 * <p><strong>Add reusable whitespace normalization utility.</strong>
 *
 * <p>Rules from SKB:
 *
 * <ul>
 *   <li>Normalize whitespace on request/display text without changing user-intended Arabic
 *       spelling (letters, diacritics, and digits stay as entered).
 *   <li>Collapse runs of Unicode whitespace (and NBSP) for single-line name/title fields.
 *   <li>Null-safe helpers for services, search keys, and validators.
 * </ul>
 *
 * <p>Use this class as the shared implementation. Higher-level helpers such as {@link
 * ArabicSafeStringUtils#normalizeWhitespace(String)} delegate here.
 */
public final class WhitespaceNormalization {

    /** Non-breaking space (U+00A0) — not covered by {@link Character#isWhitespace(int)}. */
    public static final int NO_BREAK_SPACE = 0x00A0;

    /** Narrow no-break space (U+202F). */
    public static final int NARROW_NO_BREAK_SPACE = 0x202F;

    /** Figure space (U+2007). */
    public static final int FIGURE_SPACE = 0x2007;

    private WhitespaceNormalization() {
    }

    /**
     * Returns {@code true} when the code point is treated as whitespace for normalization.
     *
     * <p>Includes {@link Character#isWhitespace(int)} plus common space-like separators (NBSP,
     * narrow no-break space, figure space) that Java does not always classify as whitespace.
     */
    public static boolean isWhitespaceCodePoint(int codePoint) {
        return Character.isWhitespace(codePoint)
                || codePoint == NO_BREAK_SPACE
                || codePoint == NARROW_NO_BREAK_SPACE
                || codePoint == FIGURE_SPACE;
    }

    /**
     * Collapses runs of whitespace to a single ASCII space ({@code ' '}) and trims ends.
     *
     * <p>Does <strong>not</strong> alter non-whitespace code points (Arabic letters, diacritics,
     * tatweel, digits, punctuation). Suitable for single-line bilingual fields such as names and
     * titles.
     *
     * @return {@code null} if {@code value} is null; empty string if blank after collapse
     */
    public static String collapse(String value) {
        if (value == null) {
            return null;
        }
        if (value.isEmpty()) {
            return value;
        }
        StringBuilder builder = new StringBuilder(value.length());
        boolean lastWasSpace = false;
        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);
            if (isWhitespaceCodePoint(cp)) {
                if (builder.isEmpty() || lastWasSpace) {
                    continue;
                }
                builder.append(' ');
                lastWasSpace = true;
            } else {
                builder.appendCodePoint(cp);
                lastWasSpace = false;
            }
        }
        return trimTrailingAsciiSpaces(builder);
    }

    /**
     * Trims leading and trailing whitespace code points without collapsing internal runs.
     *
     * <p>Internal spacing (including double spaces) is preserved. Use {@link #collapse(String)}
     * when single-line fields should not retain internal multi-space runs.
     *
     * @return {@code null} if {@code value} is null
     */
    public static String trim(String value) {
        if (value == null) {
            return null;
        }
        if (value.isEmpty()) {
            return value;
        }
        int start = 0;
        int end = value.length();
        while (start < end) {
            int cp = Character.codePointAt(value, start);
            if (!isWhitespaceCodePoint(cp)) {
                break;
            }
            start += Character.charCount(cp);
        }
        while (end > start) {
            int cp = Character.codePointBefore(value, end);
            if (!isWhitespaceCodePoint(cp)) {
                break;
            }
            end -= Character.charCount(cp);
        }
        if (start == 0 && end == value.length()) {
            return value;
        }
        return value.substring(start, end);
    }

    /**
     * Collapses horizontal whitespace within each line but preserves line breaks.
     *
     * <p>Use for multiline free-text fields (notes, comments, cover letters) where paragraph
     * structure must survive normalization. CR, LF, and CRLF remain as {@code '\n'} separators;
     * runs of spaces/tabs/NBSP within a line collapse to a single ASCII space; each line is
     * trimmed.
     *
     * @return {@code null} if {@code value} is null; empty string if no non-whitespace content
     */
    public static String collapseHorizontal(String value) {
        if (value == null) {
            return null;
        }
        if (value.isEmpty()) {
            return value;
        }

        StringBuilder result = new StringBuilder(value.length());
        StringBuilder line = new StringBuilder();
        boolean lastWasSpace = false;
        boolean wroteLine = false;

        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);

            if (cp == '\r') {
                // Treat CRLF as a single line break.
                if (i < value.length() && value.charAt(i) == '\n') {
                    i++;
                }
                appendCollapsedLine(result, line, wroteLine);
                wroteLine = true;
                line.setLength(0);
                lastWasSpace = false;
                continue;
            }
            if (cp == '\n') {
                appendCollapsedLine(result, line, wroteLine);
                wroteLine = true;
                line.setLength(0);
                lastWasSpace = false;
                continue;
            }

            if (isWhitespaceCodePoint(cp)) {
                if (line.isEmpty() || lastWasSpace) {
                    continue;
                }
                line.append(' ');
                lastWasSpace = true;
            } else {
                line.appendCodePoint(cp);
                lastWasSpace = false;
            }
        }

        // Final line (no trailing newline) — still append content; trailing blank line is dropped.
        String last = trimTrailingAsciiSpaces(line);
        if (!last.isEmpty()) {
            if (wroteLine) {
                result.append('\n');
            }
            result.append(last);
        }

        return result.toString();
    }

    /**
     * Returns {@code true} when {@code value} is {@code null}, empty, or only whitespace code
     * points.
     */
    public static boolean isBlank(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return true;
        }
        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);
            if (!isWhitespaceCodePoint(cp)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Negation of {@link #isBlank(CharSequence)}.
     */
    public static boolean isNotBlank(CharSequence value) {
        return !isBlank(value);
    }

    private static void appendCollapsedLine(StringBuilder result, StringBuilder line, boolean wroteLine) {
        String collapsed = trimTrailingAsciiSpaces(line);
        if (wroteLine) {
            result.append('\n');
        }
        result.append(collapsed);
    }

    private static String trimTrailingAsciiSpaces(StringBuilder builder) {
        int end = builder.length();
        while (end > 0 && builder.charAt(end - 1) == ' ') {
            end--;
        }
        if (end < builder.length()) {
            builder.setLength(end);
        }
        return builder.toString();
    }
}
