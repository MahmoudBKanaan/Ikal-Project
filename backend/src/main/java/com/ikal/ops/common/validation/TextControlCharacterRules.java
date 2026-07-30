package com.ikal.ops.common.validation;

/**
 * Shared rules for rejecting control characters in request text fields (SKB §8.7).
 *
 * <p><strong>Add validation against control characters in request text fields where
 * appropriate.</strong>
 *
 * <p><strong>Add tests rejecting control characters and unsafe HTML where not allowed.</strong>
 * Coverage is in {@code ControlCharactersAndUnsafeHtmlRejectionTest}.
 *
 * <p>Validation must reject control characters while still allowing Arabic letters, spaces,
 * punctuation, Arabic numerals, and English text.
 */
public final class TextControlCharacterRules {

    private TextControlCharacterRules() {
    }

    /**
     * Returns {@code true} if {@code value} contains a disallowed control character.
     *
     * <p>Uses {@link Character#isISOControl(char)} (C0 controls, DEL, and C1 controls). Space
     * ({@code U+0020}) is <em>not</em> a control character and is always allowed.
     *
     * @param value text to inspect (null is treated as free of controls)
     * @param allowNewlines when {@code true}, {@code \n} and {@code \r} are allowed (multiline fields)
     * @param allowTabs when {@code true}, {@code \t} is allowed
     */
    public static boolean containsDisallowedControlCharacter(
            CharSequence value,
            boolean allowNewlines,
            boolean allowTabs) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); ) {
            int codePoint = Character.codePointAt(value, i);
            i += Character.charCount(codePoint);
            if (!isDisallowedControl(codePoint, allowNewlines, allowTabs)) {
                continue;
            }
            return true;
        }
        return false;
    }

    /**
     * Returns {@code true} when the value has no disallowed control characters (null/empty pass).
     */
    public static boolean hasNoDisallowedControlCharacters(
            CharSequence value,
            boolean allowNewlines,
            boolean allowTabs) {
        return !containsDisallowedControlCharacter(value, allowNewlines, allowTabs);
    }

    /**
     * Default single-line rule: no ISO control characters at all (no CR/LF/TAB).
     */
    public static boolean hasNoControlCharacters(CharSequence value) {
        return hasNoDisallowedControlCharacters(value, false, false);
    }

    static boolean isDisallowedControl(int codePoint, boolean allowNewlines, boolean allowTabs) {
        if (codePoint == '\n' || codePoint == '\r') {
            return !allowNewlines;
        }
        if (codePoint == '\t') {
            return !allowTabs;
        }
        // Character.isISOControl only accepts BMP char; use code point form for full range.
        if (codePoint <= 0xFFFF) {
            return Character.isISOControl((char) codePoint);
        }
        // Supplementary planes: treat C1-equivalent / format controls conservatively via category.
        int type = Character.getType(codePoint);
        return type == Character.CONTROL
                || type == Character.FORMAT
                || type == Character.PRIVATE_USE
                || type == Character.SURROGATE
                || type == Character.UNASSIGNED;
    }
}
