package com.ikal.ops.common.validation;

/**
 * Reusable Arabic-safe string validation utilities (SKB §8.7).
 *
 * <p><strong>Add reusable Arabic-safe string validation utilities.</strong>
 *
 * <p><strong>Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation,
 * Arabic numerals, and mixed Arabic/English text.</strong> Coverage is in
 * {@code ArabicContentValidationTest}.
 *
 * <p>Rules from SKB:
 *
 * <ul>
 *   <li>Must <strong>not</strong> reject Arabic characters.
 *   <li>Count length by <strong>Unicode code points</strong>, not bytes (and not UTF-16 {@code
 *       char} units alone).
 *   <li>Allow Arabic letters, spaces, punctuation, Arabic numerals, and English text where
 *       appropriate.
 *   <li>Reject control characters.
 *   <li>Reject dangerous HTML/script content unless the field is trusted rich text (then use
 *       {@link RichTextSanitizer}).
 *   <li>Normalize whitespace without changing user-intended Arabic spelling.
 * </ul>
 */
public final class ArabicSafeStringUtils {

    /** Arabic-Indic digits ٠-٩ (U+0660–U+0669). */
    public static final int ARABIC_INDIC_DIGIT_ZERO = 0x0660;

    public static final int ARABIC_INDIC_DIGIT_NINE = 0x0669;

    /** Extended Arabic-Indic digits ۰-۹ (U+06F0–U+06F9). */
    public static final int EXTENDED_ARABIC_INDIC_DIGIT_ZERO = 0x06F0;

    public static final int EXTENDED_ARABIC_INDIC_DIGIT_NINE = 0x06F9;

    private ArabicSafeStringUtils() {
    }

    /**
     * Counts Unicode code points (SKB: not bytes). Surrogate pairs count as one code point.
     *
     * <p>Delegates to {@link UnicodeCodePointLength#of(CharSequence)}.
     */
    public static int codePointLength(CharSequence value) {
        return UnicodeCodePointLength.of(value);
    }

    /**
     * Returns {@code true} when {@code value} has at most {@code maxCodePoints} code points.
     * {@code null} is treated as length 0.
     *
     * <p>Delegates to {@link UnicodeCodePointLength#isAtMost(CharSequence, int)}.
     */
    public static boolean isWithinMaxCodePoints(CharSequence value, int maxCodePoints) {
        return UnicodeCodePointLength.isAtMost(value, maxCodePoints);
    }

    /**
     * Returns {@code true} if any code point has {@link Character.UnicodeScript#ARABIC}.
     */
    public static boolean containsArabicScript(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.ARABIC) {
                return true;
            }
        }
        return false;
    }

    /**
     * Arabic letter or combining mark commonly used in Arabic orthography (including diacritics /
     * tatweel). Must not be rejected by validation.
     */
    public static boolean isArabicLetterOrMark(int codePoint) {
        if (Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.ARABIC) {
            return true;
        }
        int type = Character.getType(codePoint);
        // Tatweel / presentation forms often still ARABIC script; also allow general marks on letters.
        return type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
    }

    public static boolean isArabicIndicDigit(int codePoint) {
        return (codePoint >= ARABIC_INDIC_DIGIT_ZERO && codePoint <= ARABIC_INDIC_DIGIT_NINE)
                || (codePoint >= EXTENDED_ARABIC_INDIC_DIGIT_ZERO
                        && codePoint <= EXTENDED_ARABIC_INDIC_DIGIT_NINE);
    }

    public static boolean isWesternDigit(int codePoint) {
        return codePoint >= '0' && codePoint <= '9';
    }

    /**
     * Collapses Unicode whitespace runs to a single ASCII space and trims ends.
     *
     * <p>Does <strong>not</strong> alter Arabic letters, diacritics, or digits (preserves
     * user-intended Arabic spelling in display fields).
     *
     * <p>Delegates to {@link WhitespaceNormalization#collapse(String)}.
     */
    public static String normalizeWhitespace(String value) {
        return WhitespaceNormalization.collapse(value);
    }

    /**
     * Detects dangerous HTML/script patterns for plain-text fields (SKB §8.7). Not a full HTML
     * sanitizer — use a dedicated sanitizer for trusted rich text.
     *
     * <p>Delegates to {@link DangerousHtmlDetection#containsDangerousHtml(CharSequence)}.
     */
    public static boolean containsDangerousMarkup(CharSequence value) {
        return DangerousHtmlDetection.containsDangerousHtml(value);
    }

    /**
     * Plain-text safety: no disallowed control characters and no dangerous markup.
     * Arabic text is allowed.
     */
    public static boolean isSafePlainText(CharSequence value) {
        if (value == null) {
            return true;
        }
        return TextControlCharacterRules.hasNoControlCharacters(value)
                && !containsDangerousMarkup(value);
    }

    /**
     * Whether a code point is allowed in bilingual name/description-style fields: letters (any
     * script including Arabic and Latin), combining marks, digits (Western + Arabic-Indic), spaces,
     * and punctuation — but not control characters.
     */
    public static boolean isAllowedBilingualTextCodePoint(int codePoint) {
        if (TextControlCharacterRules.isDisallowedControl(codePoint, false, false)) {
            return false;
        }
        if (Character.isLetter(codePoint) || isArabicLetterOrMark(codePoint)) {
            return true;
        }
        if (isWesternDigit(codePoint) || isArabicIndicDigit(codePoint)) {
            return true;
        }
        if (Character.isSpaceChar(codePoint) || codePoint == ' ') {
            return true;
        }
        int type = Character.getType(codePoint);
        return type == Character.CONNECTOR_PUNCTUATION
                || type == Character.DASH_PUNCTUATION
                || type == Character.START_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.OTHER_PUNCTUATION
                || type == Character.CURRENCY_SYMBOL
                || type == Character.MATH_SYMBOL
                || type == Character.OTHER_SYMBOL
                || type == Character.MODIFIER_SYMBOL;
    }

    /**
     * Returns {@code true} when every code point is allowed bilingual plain text (or value is
     * null/empty). Does not reject Arabic.
     */
    public static boolean isAllowedBilingualText(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return true;
        }
        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);
            if (!isAllowedBilingualTextCodePoint(cp)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Full plain-text check used by services/validators: bilingual-safe characters, no controls, no
     * dangerous markup, optional max code-point length.
     *
     * @param maxCodePoints maximum length in code points; use negative to skip the length check
     */
    public static boolean isValidArabicSafePlainText(CharSequence value, int maxCodePoints) {
        if (value == null) {
            return true;
        }
        if (maxCodePoints >= 0 && !isWithinMaxCodePoints(value, maxCodePoints)) {
            return false;
        }
        if (!isSafePlainText(value)) {
            return false;
        }
        return isAllowedBilingualText(value);
    }

    /**
     * Convenience overload without a max length constraint.
     */
    public static boolean isValidArabicSafePlainText(CharSequence value) {
        return isValidArabicSafePlainText(value, -1);
    }

    /**
     * Result object for callers that need a reason code (optional use).
     */
    public enum FailureReason {
        NONE,
        TOO_LONG,
        CONTROL_CHARACTERS,
        DANGEROUS_MARKUP,
        DISALLOWED_CHARACTERS
    }

    /**
     * Validates and returns the first failure reason, or {@link FailureReason#NONE}.
     */
    public static FailureReason validateArabicSafePlainText(CharSequence value, int maxCodePoints) {
        if (value == null) {
            return FailureReason.NONE;
        }
        if (maxCodePoints >= 0 && !isWithinMaxCodePoints(value, maxCodePoints)) {
            return FailureReason.TOO_LONG;
        }
        if (!TextControlCharacterRules.hasNoControlCharacters(value)) {
            return FailureReason.CONTROL_CHARACTERS;
        }
        if (containsDangerousMarkup(value)) {
            return FailureReason.DANGEROUS_MARKUP;
        }
        if (!isAllowedBilingualText(value)) {
            return FailureReason.DISALLOWED_CHARACTERS;
        }
        return FailureReason.NONE;
    }

    /**
     * Lowercases only Latin letters for case-insensitive comparisons; leaves Arabic unchanged.
     * (Utility for search keys — does not mutate display fields.)
     */
    public static String lowerCaseLatinOnly(String value) {
        if (value == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);
            if (cp <= 0x7F && Character.isUpperCase(cp)) {
                builder.appendCodePoint(Character.toLowerCase(cp));
            } else {
                builder.appendCodePoint(cp);
            }
        }
        return builder.toString();
    }

    /**
     * For diagnostics / tests: describe whether Arabic is present without rejecting it.
     */
    public static String describeScriptMix(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return "empty";
        }
        boolean arabic = containsArabicScript(value);
        boolean latin = false;
        for (int i = 0; i < value.length(); ) {
            int cp = Character.codePointAt(value, i);
            i += Character.charCount(cp);
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.LATIN) {
                latin = true;
                break;
            }
        }
        if (arabic && latin) {
            return "arabic+latin";
        }
        if (arabic) {
            return "arabic";
        }
        if (latin) {
            return "latin";
        }
        return "other";
    }
}
