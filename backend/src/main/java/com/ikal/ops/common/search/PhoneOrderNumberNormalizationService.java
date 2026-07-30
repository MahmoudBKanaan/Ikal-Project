package com.ikal.ops.common.search;

/**
 * Reusable phone and order-number normalization (SKB §8.6).
 *
 * <p><strong>Add reusable phone/order number normalization service.</strong>
 *
 * <p>Used for search indexes, OTP rate-limit keys, and lookup by customer phone or order token.
 * Normalization is for matching only — original display values stay as entered.
 */
public interface PhoneOrderNumberNormalizationService {

    /**
     * Normalizes a phone number for search/match.
     *
     * <ul>
     *   <li>Maps Arabic-Indic / Extended Arabic-Indic digits to Western 0–9.
     *   <li>Strips spaces, dashes, parentheses, dots, and similar separators.
     *   <li>Accepts optional {@code +} / {@code 00} international prefix.
     *   <li>Canonicalizes common Saudi mobile forms ({@code 05…}, {@code 5…}, {@code 9665…},
     *       {@code +9665…}) to a digits-only form starting with {@code 966} when possible.
     * </ul>
     *
     * @return normalized digits (no {@code +}), or {@code null} if input is null; empty if blank
     *     after strip
     */
    String normalizePhone(String raw);

    /**
     * Normalizes an order number / order code for search/match.
     *
     * <ul>
     *   <li>Maps Arabic-Indic digits to Western 0–9.
     *   <li>Uppercases Latin letters.
     *   <li>Keeps only {@code A–Z}, {@code 0–9}; strips separators and other punctuation.
     * </ul>
     */
    String normalizeOrderNumber(String raw);

    /**
     * Strips to Western digits only (after Arabic digit mapping). Useful for OTP keys and
     * order-id numeric fragments.
     */
    String normalizeDigitsOnly(String raw);

    /**
     * Returns {@code true} when both values normalize to the same phone key.
     */
    boolean phonesMatch(String left, String right);

    /**
     * Returns {@code true} when both values normalize to the same order-number key.
     */
    boolean orderNumbersMatch(String left, String right);
}
