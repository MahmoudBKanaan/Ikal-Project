package com.ikal.ops.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money scale / precision constants matching SKB §34.4 and database money standards.
 *
 * <p><strong>Add money value validation utilities.</strong>
 *
 * <p>Database pattern: {@code numeric(19, 4)} — up to 19 significant digits with 4 fractional
 * digits. Default currency is {@link CurrencyCodes#SAR} (SAR-first).
 */
public final class MoneyConstants {

    /**
     * Default currency code for Ikal operations (Saudi Riyal). Prefer {@link CurrencyCodes#SAR}.
     */
    public static final String DEFAULT_CURRENCY = CurrencyCodes.SAR;

    /**
     * Fractional digits for money amounts (PostgreSQL {@code numeric(19, 4)}).
     */
    public static final int SCALE = 4;

    /**
     * Maximum precision (total significant digits) for money amounts.
     */
    public static final int PRECISION = 19;

    /**
     * Maximum digits to the left of the decimal point when scale is fixed at {@link #SCALE}.
     */
    public static final int MAX_INTEGER_DIGITS = PRECISION - SCALE;

    /**
     * Default rounding for money calculations and normalization (half-up).
     */
    public static final RoundingMode DEFAULT_ROUNDING = RoundingMode.HALF_UP;

    /**
     * Canonical zero money amount at money scale.
     */
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

    private MoneyConstants() {
    }
}
