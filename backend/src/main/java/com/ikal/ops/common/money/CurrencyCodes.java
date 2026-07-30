package com.ikal.ops.common.money;

import java.util.Currency;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * ISO 4217 currency code constants and format checks (SKB §18.1, §34.4).
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 *
 * <p>Ikal's operational default is Saudi Riyal ({@link #SAR}). Other ISO codes may appear when a
 * domain explicitly supports multi-currency; prefer {@link Currencies} for SAR-first resolution.
 */
public final class CurrencyCodes {

    /**
     * Saudi Riyal — default company and money currency for Ikal operations (SKB §18.1).
     */
    public static final String SAR = "SAR";

    /**
     * Default currency for Ikal (alias of {@link #SAR}).
     */
    public static final String DEFAULT = SAR;

    /**
     * ISO 4217 alphabetic code pattern after normalization (exactly three A–Z letters).
     */
    private static final Pattern ISO_ALPHA_CODE = Pattern.compile("^[A-Z]{3}$");

    /**
     * MVP / Saudi-operations first-class currency set (SAR-first). Expand only when product enables
     * multi-currency settlement.
     */
    public static final Set<String> SAR_FIRST_SUPPORTED = Set.of(SAR);

    private CurrencyCodes() {
    }

    /**
     * Returns {@code true} when {@code code} is non-blank and equals {@link #SAR} ignoring case
     * after trim.
     */
    public static boolean isSar(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        return SAR.equalsIgnoreCase(code.trim());
    }

    /**
     * Returns {@code true} when the code is exactly three Latin letters (not yet JDK ISO lookup).
     */
    public static boolean isWellFormed(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        return ISO_ALPHA_CODE.matcher(code.trim().toUpperCase(Locale.ROOT)).matches();
    }

    /**
     * Returns {@code true} when the code is a known ISO 4217 alphabetic currency via {@link
     * Currency#getInstance(String)}.
     */
    public static boolean isIso4217(String code) {
        if (!isWellFormed(code)) {
            return false;
        }
        try {
            Currency.getInstance(code.trim().toUpperCase(Locale.ROOT));
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
