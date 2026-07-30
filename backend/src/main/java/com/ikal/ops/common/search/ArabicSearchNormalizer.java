package com.ikal.ops.common.search;

/**
 * Pure Arabic search normalization (SKB §8.6) — no Spring dependency.
 *
 * <p>Used by {@link DefaultArabicSearchNormalizationService} and domain entities that maintain
 * {@code normalized_search_text} columns.
 *
 * <p><strong>Add normalized search columns where SKB v3 requires Arabic search.</strong>
 */
public final class ArabicSearchNormalizer {

    /** Tatweel / kashida. */
    private static final int TATWEEL = 0x0640;

    private static final int TASHKEEL_START = 0x064B;
    private static final int TASHKEEL_END = 0x065F;
    private static final int SUPERSCRIPT_ALEF = 0x0670;
    private static final int ARABIC_SIGN_START = 0x0610;
    private static final int ARABIC_SIGN_END = 0x061A;
    private static final int QURANIC_MARKS_START = 0x06D6;
    private static final int QURANIC_MARKS_END = 0x06ED;
    private static final int ARABIC_EXTENDED_MARKS_START = 0x08D3;
    private static final int ARABIC_EXTENDED_MARKS_END = 0x08FF;

    private static final int ALEF = 0x0627;
    private static final int ALEF_WITH_MADDA = 0x0622;
    private static final int ALEF_WITH_HAMZA_ABOVE = 0x0623;
    private static final int ALEF_WITH_HAMZA_BELOW = 0x0625;
    private static final int ALEF_WASLA = 0x0671;
    private static final int ALEF_WITH_WAVY_HAMZA_ABOVE = 0x0672;
    private static final int ALEF_WITH_WAVY_HAMZA_BELOW = 0x0673;
    private static final int HIGH_HAMZA_ALEF = 0x0675;

    private static final int YEH = 0x064A;
    private static final int ALEF_MAQSURA = 0x0649;
    private static final int TEH_MARBUTA = 0x0629;
    private static final int HEH = 0x0647;

    private static final int ARABIC_INDIC_DIGIT_ZERO = 0x0660;
    private static final int ARABIC_INDIC_DIGIT_NINE = 0x0669;
    private static final int EXT_ARABIC_INDIC_DIGIT_ZERO = 0x06F0;
    private static final int EXT_ARABIC_INDIC_DIGIT_NINE = 0x06F9;

    private ArabicSearchNormalizer() {
    }

    /**
     * Produces a normalized search key from original display text. Optional Arabic diacritics are
     * removed from the returned search key only; the supplied display value is never mutated.
     */
    public static String normalizeForSearch(String original) {
        return normalize(original, false);
    }

    /**
     * Produces a normalized phone/order token. Arabic-Indic and Extended Arabic-Indic digits are
     * mapped to Western digits; existing Western digits pass through unchanged.
     */
    public static String normalizeForPhoneOrOrderSearch(String original) {
        return normalize(original, true);
    }

    /**
     * Builds a single search blob from bilingual name parts (order: AR then EN).
     */
    public static String normalizeBilingualName(String nameAr, String nameEn) {
        StringBuilder combined = new StringBuilder();
        if (nameAr != null && !nameAr.isBlank()) {
            combined.append(nameAr.trim());
        }
        if (nameEn != null && !nameEn.isBlank()) {
            if (!combined.isEmpty()) {
                combined.append(' ');
            }
            combined.append(nameEn.trim());
        }
        return normalizeForSearch(combined.toString());
    }

    private static String normalize(String original, boolean mapDigitsToWestern) {
        if (original == null) {
            return null;
        }
        if (original.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder(original.length());
        boolean lastWasSpace = false;

        for (int i = 0; i < original.length(); ) {
            int cp = Character.codePointAt(original, i);
            i += Character.charCount(cp);

            if (cp == TATWEEL) {
                continue;
            }
            if (isArabicDiacritic(cp)) {
                continue;
            }

            if (isAlefVariant(cp)) {
                cp = ALEF;
            } else if (cp == ALEF_MAQSURA) {
                cp = YEH;
            } else if (cp == TEH_MARBUTA) {
                cp = HEH;
            } else if (mapDigitsToWestern && isArabicIndicDigit(cp)) {
                cp = '0' + (cp - ARABIC_INDIC_DIGIT_ZERO);
            } else if (mapDigitsToWestern && isExtendedArabicIndicDigit(cp)) {
                cp = '0' + (cp - EXT_ARABIC_INDIC_DIGIT_ZERO);
            } else if (cp <= 0x7F && Character.isUpperCase(cp)) {
                cp = Character.toLowerCase(cp);
            }

            if (Character.isWhitespace(cp) || cp == 0x00A0) {
                if (builder.isEmpty() || lastWasSpace) {
                    continue;
                }
                builder.append(' ');
                lastWasSpace = true;
                continue;
            }

            builder.appendCodePoint(cp);
            lastWasSpace = false;
        }

        int end = builder.length();
        while (end > 0 && builder.charAt(end - 1) == ' ') {
            end--;
        }
        if (end < builder.length()) {
            builder.setLength(end);
        }
        return builder.toString();
    }

    private static boolean isArabicDiacritic(int cp) {
        if (cp == SUPERSCRIPT_ALEF
                || (cp >= ARABIC_SIGN_START && cp <= ARABIC_SIGN_END)
                || (cp >= TASHKEEL_START && cp <= TASHKEEL_END)
                || (cp >= QURANIC_MARKS_START && cp <= QURANIC_MARKS_END)
                || (cp >= ARABIC_EXTENDED_MARKS_START && cp <= ARABIC_EXTENDED_MARKS_END)) {
            int type = Character.getType(cp);
            return type == Character.NON_SPACING_MARK
                    || type == Character.COMBINING_SPACING_MARK
                    || type == Character.ENCLOSING_MARK;
        }
        return false;
    }

    private static boolean isAlefVariant(int cp) {
        return cp == ALEF_WITH_MADDA
                || cp == ALEF_WITH_HAMZA_ABOVE
                || cp == ALEF_WITH_HAMZA_BELOW
                || cp == ALEF_WASLA
                || cp == ALEF_WITH_WAVY_HAMZA_ABOVE
                || cp == ALEF_WITH_WAVY_HAMZA_BELOW
                || cp == HIGH_HAMZA_ALEF;
    }

    private static boolean isArabicIndicDigit(int cp) {
        return cp >= ARABIC_INDIC_DIGIT_ZERO && cp <= ARABIC_INDIC_DIGIT_NINE;
    }

    private static boolean isExtendedArabicIndicDigit(int cp) {
        return cp >= EXT_ARABIC_INDIC_DIGIT_ZERO && cp <= EXT_ARABIC_INDIC_DIGIT_NINE;
    }
}
