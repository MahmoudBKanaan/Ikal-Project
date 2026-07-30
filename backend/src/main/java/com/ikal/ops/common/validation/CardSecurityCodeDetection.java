package com.ikal.ops.common.validation;

import java.util.regex.Pattern;

/** Detects labeled CVV/CVC values without retaining or exposing the security code. */
public final class CardSecurityCodeDetection {
    private static final Pattern LABELED_SECURITY_CODE = Pattern.compile(
            "(?i)(?:\\bcvv2?\\b|\\bcvc2?\\b|\\bcard[ _-]?verification[ _-]?(?:value|code)\\b|"
                    + "\\bcard[ _-]?security[ _-]?code\\b|\\bsecurity[ _-]?code\\b)"
                    + "\\s*(?:[:=]|[-_])?\\s*\\d{3,4}\\b");

    private CardSecurityCodeDetection() { }

    public static boolean containsCardSecurityCode(String value) {
        return value != null && LABELED_SECURITY_CODE.matcher(value).find();
    }
}
