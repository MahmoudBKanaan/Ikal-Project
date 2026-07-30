package com.ikal.ops.common.validation;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Detects plausible raw primary account numbers without retaining or logging their value. */
public final class RawCardNumberDetection {
    private static final Pattern POSSIBLE_PAN = Pattern.compile(
            "(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)");

    private RawCardNumberDetection() { }

    public static boolean containsRawCardNumber(String value) {
        if (value == null || value.isEmpty()) return false;
        Matcher matcher = POSSIBLE_PAN.matcher(value);
        while (matcher.find()) {
            String digits = matcher.group().replace(" ", "").replace("-", "");
            if (digits.charAt(0) != '0' && isLuhnValid(digits)) return true;
        }
        return false;
    }

    private static boolean isLuhnValid(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int index = digits.length() - 1; index >= 0; index--) {
            int digit = digits.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
