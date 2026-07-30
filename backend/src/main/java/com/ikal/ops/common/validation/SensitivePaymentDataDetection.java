package com.ikal.ops.common.validation;

import java.util.regex.Pattern;

/** Detects payment secrets that must remain inside hosted/tokenized provider systems. */
public final class SensitivePaymentDataDetection {
    private static final Pattern LABELED_SECRET = Pattern.compile(
            "(?i)\\b(?:payment[ _-]?token|card[ _-]?token|track[ _-]?(?:1|2|data)|"
                    + "magnetic[ _-]?stripe|pin[ _-]?block|card[ _-]?pin|cryptogram|"
                    + "card[ _-]?(?:expiry|expiration)|expiry[ _-]?(?:date|month|year)|"
                    + "cardholder[ _-]?(?:name|authentication[ _-]?value)|"
                    + "authentication[ _-]?value)\\b"
                    + "\\s*(?::|=|[-_]|\\s)\\s*[^\\s,;&}]+");

    private SensitivePaymentDataDetection() { }

    public static boolean containsSensitivePaymentData(String value) {
        return value != null && LABELED_SECRET.matcher(value).find();
    }
}
