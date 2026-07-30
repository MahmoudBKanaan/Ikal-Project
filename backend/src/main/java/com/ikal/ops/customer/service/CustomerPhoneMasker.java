package com.ikal.ops.customer.service;

public final class CustomerPhoneMasker {
    private static final int VISIBLE_DIGITS = 4;

    private CustomerPhoneMasker() {
    }

    public static String mask(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String digits = phone.codePoints()
                .filter(Character::isDigit)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        int digitCount = digits.codePointCount(0, digits.length());
        if (digitCount <= VISIBLE_DIGITS) {
            return "*".repeat(digitCount);
        }
        int suffixStart = digits.offsetByCodePoints(0, digitCount - VISIBLE_DIGITS);
        return "*".repeat(digitCount - VISIBLE_DIGITS) + digits.substring(suffixStart);
    }
}
