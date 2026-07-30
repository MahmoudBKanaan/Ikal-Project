package com.ikal.ops.common.validation;

/**
 * Reusable Unicode code-point length utilities (SKB §8.7).
 *
 * <p><strong>Add reusable Unicode code-point length validator.</strong>
 *
 * <p>Length must be counted by Unicode <strong>code points</strong>, not UTF-8/UTF-16 bytes and not
 * solely by {@link String#length()} (which counts UTF-16 code units). This matters for Arabic text
 * with combining marks and for supplementary-plane characters (e.g. emoji).
 */
public final class UnicodeCodePointLength {

    private UnicodeCodePointLength() {
    }

    /**
     * Counts Unicode code points in {@code value}. {@code null} and empty yield {@code 0}.
     * Surrogate pairs count as one code point.
     */
    public static int of(CharSequence value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        if (value instanceof String string) {
            return string.codePointCount(0, string.length());
        }
        return value.toString().codePointCount(0, value.length());
    }

    /**
     * Returns {@code true} when code-point length is between {@code min} and {@code max} inclusive.
     * {@code null} is treated as length {@code 0}.
     *
     * @throws IllegalArgumentException if {@code min < 0}, {@code max < 0}, or {@code min > max}
     */
    public static boolean isBetween(CharSequence value, int min, int max) {
        validateBounds(min, max);
        int length = of(value);
        return length >= min && length <= max;
    }

    /**
     * Returns {@code true} when code-point length is at most {@code max} (inclusive).
     * {@code null} is treated as length {@code 0}.
     */
    public static boolean isAtMost(CharSequence value, int max) {
        if (max < 0) {
            throw new IllegalArgumentException("max must be >= 0");
        }
        return of(value) <= max;
    }

    /**
     * Returns {@code true} when code-point length is at least {@code min} (inclusive).
     * {@code null} is treated as length {@code 0}.
     */
    public static boolean isAtLeast(CharSequence value, int min) {
        if (min < 0) {
            throw new IllegalArgumentException("min must be >= 0");
        }
        return of(value) >= min;
    }

    private static void validateBounds(int min, int max) {
        if (min < 0) {
            throw new IllegalArgumentException("min must be >= 0");
        }
        if (max < 0) {
            throw new IllegalArgumentException("max must be >= 0");
        }
        if (min > max) {
            throw new IllegalArgumentException("min must be <= max");
        }
    }
}
