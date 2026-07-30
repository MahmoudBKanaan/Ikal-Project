package com.ikal.ops.common.money;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Currency validation with <strong>SAR-first</strong> behavior (SKB §18.1, §34.4).
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>Default / company currency is {@link CurrencyCodes#SAR}
 *   <li>Blank or null optional inputs resolve to {@code SAR} via {@link #resolve(String)}
 *   <li>Stored codes are normalized to uppercase 3-letter ISO 4217
 *   <li>SAR is always accepted; other ISO codes require explicit multi-currency acceptance
 *   <li>Never invent non-ISO codes; reject malformed values
 * </ul>
 *
 * @see CurrencyCodes
 * @see MoneyValues
 */
public final class Currencies {

    private Currencies() {
    }

    /**
     * Default operational currency ({@link CurrencyCodes#SAR}).
     */
    public static String defaultCurrency() {
        return CurrencyCodes.DEFAULT;
    }

    /**
     * Normalizes a currency code: trim + uppercase. Does not default blank values.
     *
     * @throws IllegalArgumentException if null/blank or not well-formed 3-letter
     */
    public static String normalize(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("currency is required");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!CurrencyCodes.isWellFormed(normalized)) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        return normalized;
    }

    /**
     * SAR-first resolution: {@code null}/blank → {@link CurrencyCodes#SAR}; otherwise normalize and
     * require a valid ISO 4217 code (SAR always included).
     */
    public static String resolve(String code) {
        if (code == null || code.isBlank()) {
            return CurrencyCodes.SAR;
        }
        return requireValidIso(code);
    }

    /**
     * Resolves with SAR default, then requires the code is in the SAR-first supported set (MVP:
     * SAR only) unless {@code allowAnyIso} is true.
     */
    public static String resolveSarFirst(String code) {
        String resolved = resolve(code);
        if (!CurrencyCodes.SAR_FIRST_SUPPORTED.contains(resolved)) {
            throw new IllegalArgumentException(
                    "currency is not supported in SAR-first mode: " + resolved);
        }
        return resolved;
    }

    /**
     * Requires a non-blank ISO 4217 currency code (no defaulting).
     */
    public static String requireValidIso(String code) {
        String normalized = normalize(code);
        if (!CurrencyCodes.isIso4217(normalized)) {
            throw new IllegalArgumentException("currency must be a valid ISO 4217 code");
        }
        return normalized;
    }

    /**
     * Requires ISO currency and membership in {@code allowed}. {@link CurrencyCodes#SAR} should
     * normally be included by callers for SAR-first endpoints.
     */
    public static String requireAllowed(String code, Set<String> allowed) {
        Objects.requireNonNull(allowed, "allowed is required");
        if (allowed.isEmpty()) {
            throw new IllegalArgumentException("allowed currency set must not be empty");
        }
        String normalized = requireValidIso(code);
        Set<String> normalizedAllowed = normalizeAllowed(allowed);
        if (!normalizedAllowed.contains(normalized)) {
            throw new IllegalArgumentException("currency is not allowed: " + normalized);
        }
        return normalized;
    }

    /**
     * Requires the currency to be SAR (after optional resolve of blank → SAR).
     */
    public static String requireSar(String code) {
        String resolved = resolve(code);
        if (!CurrencyCodes.isSar(resolved)) {
            throw new IllegalArgumentException("currency must be SAR");
        }
        return CurrencyCodes.SAR;
    }

    /**
     * Returns {@code true} when the code is blank/null-safe SAR-first valid ISO (blank is not valid
     * here — use {@link #isResolvable(String)}).
     */
    public static boolean isValidIso(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        try {
            requireValidIso(code);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Returns {@code true} when {@link #resolve(String)} would succeed (blank → SAR, or valid ISO).
     */
    public static boolean isResolvable(String code) {
        try {
            resolve(code);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Returns {@code true} when resolve yields a SAR-first supported currency (MVP: SAR only).
     */
    public static boolean isSarFirstSupported(String code) {
        try {
            resolveSarFirst(code);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Returns {@code true} when the code is the default currency (SAR).
     */
    public static boolean isDefault(String code) {
        return CurrencyCodes.isSar(code);
    }

    /**
     * Ensures two currency codes match after normalization (both required).
     */
    public static void requireSame(String left, String right) {
        String a = requireValidIso(left);
        String b = requireValidIso(right);
        if (!a.equals(b)) {
            throw new IllegalArgumentException(
                    "currency mismatch: " + a + " vs " + b);
        }
    }

    /**
     * Ensures {@code amountCurrency} matches company/default currency under SAR-first (both resolve
     * to the same code; blank amount currency → SAR).
     */
    public static void requireMatchesDefault(String amountCurrency) {
        String resolved = resolve(amountCurrency);
        if (!CurrencyCodes.SAR.equals(resolved)) {
            throw new IllegalArgumentException(
                    "amount currency must match default currency SAR (SAR-first); got " + resolved);
        }
    }

    private static Set<String> normalizeAllowed(Set<String> allowed) {
        return allowed.stream()
                .filter(Objects::nonNull)
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .filter(code -> !code.isEmpty())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
}
