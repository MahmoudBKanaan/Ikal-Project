package com.ikal.ops.complaint.service;

import com.ikal.ops.customer.service.CustomerEmailMasker;
import com.ikal.ops.customer.service.CustomerPhoneMasker;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Privacy-safe list snippet: masks contact-shaped tokens and truncates free text. */
public final class ComplaintSnippetMasker {
    static final int MAX_CODE_POINTS = 80;
    private static final Pattern EMAIL = Pattern.compile(
            "[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern PHONE = Pattern.compile(
            "(?<![0-9\\u0660-\\u0669\\u06F0-\\u06F9])"
                    + "[+]?[0-9\\u0660-\\u0669\\u06F0-\\u06F9](?:[\\s-]*[0-9\\u0660-\\u0669\\u06F0-\\u06F9]){7,}"
                    + "(?![0-9\\u0660-\\u0669\\u06F0-\\u06F9])");

    private ComplaintSnippetMasker() {
    }

    public static String snippet(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String masked = maskPhones(maskEmails(value.trim().replaceAll("\\s+", " ")));
        int count = masked.codePointCount(0, masked.length());
        if (count <= MAX_CODE_POINTS) {
            return masked;
        }
        int end = masked.offsetByCodePoints(0, MAX_CODE_POINTS);
        return masked.substring(0, end) + "…";
    }

    private static String maskEmails(String value) {
        Matcher matcher = EMAIL.matcher(value);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String masked = CustomerEmailMasker.mask(matcher.group());
            matcher.appendReplacement(out, Matcher.quoteReplacement(masked == null ? "***" : masked));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String maskPhones(String value) {
        Matcher matcher = PHONE.matcher(value);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String masked = CustomerPhoneMasker.mask(matcher.group());
            matcher.appendReplacement(out, Matcher.quoteReplacement(masked == null ? "****" : masked));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
