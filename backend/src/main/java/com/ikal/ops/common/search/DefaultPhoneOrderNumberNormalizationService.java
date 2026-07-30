package com.ikal.ops.common.search;

import org.springframework.stereotype.Service;

/**
 * Default reusable phone / order-number normalization service (SKB §8.6).
 *
 * <p><strong>Add reusable phone/order number normalization service.</strong>
 *
 * <p>Complements {@link ArabicSearchNormalizationService} with digit-centric rules for Saudi mobile
 * phones and opaque order codes.
 */
@Service
public class DefaultPhoneOrderNumberNormalizationService implements PhoneOrderNumberNormalizationService {

    private static final int ARABIC_INDIC_DIGIT_ZERO = 0x0660;
    private static final int ARABIC_INDIC_DIGIT_NINE = 0x0669;
    private static final int EXT_ARABIC_INDIC_DIGIT_ZERO = 0x06F0;
    private static final int EXT_ARABIC_INDIC_DIGIT_NINE = 0x06F9;

    private static final String SAUDI_COUNTRY_CODE = "966";

    @Override
    public String normalizePhone(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = normalizeDigitsOnly(raw);
        if (digits.isEmpty()) {
            return "";
        }
        return canonicalizeSaudiMobile(digits);
    }

    @Override
    public String normalizeOrderNumber(String raw) {
        if (raw == null) {
            return null;
        }
        if (raw.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); ) {
            int cp = Character.codePointAt(raw, i);
            i += Character.charCount(cp);
            cp = mapArabicIndicDigitToWestern(cp);
            if (cp >= '0' && cp <= '9') {
                builder.append((char) cp);
            } else if (cp <= 0x7F && Character.isLetter(cp)) {
                builder.append(Character.toUpperCase((char) cp));
            }
            // strip separators / other chars
        }
        return builder.toString();
    }

    @Override
    public String normalizeDigitsOnly(String raw) {
        if (raw == null) {
            return null;
        }
        if (raw.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); ) {
            int cp = Character.codePointAt(raw, i);
            i += Character.charCount(cp);
            cp = mapArabicIndicDigitToWestern(cp);
            if (cp >= '0' && cp <= '9') {
                builder.append((char) cp);
            }
            // ignore +, spaces, dashes, letters, etc.
        }
        return builder.toString();
    }

    @Override
    public boolean phonesMatch(String left, String right) {
        if (left == null && right == null) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        String n1 = normalizePhone(left);
        String n2 = normalizePhone(right);
        if (n1.isEmpty() || n2.isEmpty()) {
            return n1.equals(n2);
        }
        return n1.equals(n2) || n1.endsWith(n2) || n2.endsWith(n1);
    }

    @Override
    public boolean orderNumbersMatch(String left, String right) {
        if (left == null && right == null) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        return normalizeOrderNumber(left).equals(normalizeOrderNumber(right));
    }

    /**
     * Canonical Saudi mobile search form: {@code 9665XXXXXXXX} when input is a recognizable
     * local/international mobile; otherwise returns digits as-is.
     */
    static String canonicalizeSaudiMobile(String digits) {
        String d = digits;
        // Strip leading international 00
        if (d.startsWith("00")) {
            d = d.substring(2);
        }
        // 05XXXXXXXX (10 digits national)
        if (d.length() == 10 && d.startsWith("05")) {
            return SAUDI_COUNTRY_CODE + d.substring(1);
        }
        // 5XXXXXXXX (9 digits without trunk 0)
        if (d.length() == 9 && d.startsWith("5")) {
            return SAUDI_COUNTRY_CODE + d;
        }
        // 9665XXXXXXXX already international without +
        if (d.startsWith(SAUDI_COUNTRY_CODE) && d.length() >= 12) {
            return d;
        }
        // 96605… occasional mistaken form → 9665…
        if (d.startsWith(SAUDI_COUNTRY_CODE + "0") && d.length() >= 13) {
            return SAUDI_COUNTRY_CODE + d.substring(SAUDI_COUNTRY_CODE.length() + 1);
        }
        return d;
    }

    static int mapArabicIndicDigitToWestern(int codePoint) {
        if (codePoint >= ARABIC_INDIC_DIGIT_ZERO && codePoint <= ARABIC_INDIC_DIGIT_NINE) {
            return '0' + (codePoint - ARABIC_INDIC_DIGIT_ZERO);
        }
        if (codePoint >= EXT_ARABIC_INDIC_DIGIT_ZERO && codePoint <= EXT_ARABIC_INDIC_DIGIT_NINE) {
            return '0' + (codePoint - EXT_ARABIC_INDIC_DIGIT_ZERO);
        }
        return codePoint;
    }
}
