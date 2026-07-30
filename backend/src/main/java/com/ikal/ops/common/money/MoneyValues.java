package com.ikal.ops.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Money amount validation and normalization utilities (SKB §34.4, money column standards).
 *
 * <p><strong>Add money value validation utilities.</strong>
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>Use {@link BigDecimal} only — never {@code double}/{@code float} for money
 *   <li>Scale is {@link MoneyConstants#SCALE} (4), precision {@link MoneyConstants#PRECISION} (19)
 *   <li>Non-negative by default (orders, prices, fees); signed amounts allowed when the domain
 *       requires adjustments/journal lines
 *   <li>Reject values that do not fit {@code numeric(19, 4)} without silent overflow
 * </ul>
 *
 * <p>Currency / SAR-first rules are in {@link Currencies} / {@link CurrencyCodes}. This class
 * validates <strong>amount</strong> values only.
 */
public final class MoneyValues {

    private MoneyValues() {
    }

    /**
     * Returns {@code true} when {@code amount} is non-null, non-negative, and fits {@code
     * numeric(19, 4)} without requiring rounding of extra fractional digits.
     */
    public static boolean isValid(BigDecimal amount) {
        return isValid(amount, false);
    }

    /**
     * Returns {@code true} when {@code amount} is non-null, fits money precision/scale, and is
     * non-negative unless {@code allowNegative} is true.
     */
    public static boolean isValid(BigDecimal amount, boolean allowNegative) {
        if (amount == null) {
            return false;
        }
        if (!allowNegative && amount.signum() < 0) {
            return false;
        }
        return fitsNumeric19_4(amount);
    }

    /**
     * Validates a non-negative money amount and returns it normalized to money scale.
     *
     * @throws IllegalArgumentException if null, negative, excess scale, or precision overflow
     */
    public static BigDecimal requireValid(BigDecimal amount) {
        return requireValid(amount, false);
    }

    /**
     * Validates a money amount and returns it normalized to money scale.
     *
     * @param allowNegative when {@code true}, negative amounts are accepted (adjustments, journals)
     * @throws IllegalArgumentException if invalid
     */
    public static BigDecimal requireValid(BigDecimal amount, boolean allowNegative) {
        Objects.requireNonNull(amount, "amount is required");
        if (!allowNegative && amount.signum() < 0) {
            throw new IllegalArgumentException("money amount must not be negative");
        }
        requireFitsNumeric19_4(amount);
        return normalize(amount);
    }

    /**
     * Validates a non-negative money amount without changing scale beyond validation (still
     * returns normalized scale-4 value).
     */
    public static BigDecimal requireNonNegative(BigDecimal amount) {
        return requireValid(amount, false);
    }

    /**
     * Validates a money amount that may be negative (adjustments, accounting lines).
     */
    public static BigDecimal requireSigned(BigDecimal amount) {
        return requireValid(amount, true);
    }

    /**
     * Normalizes to money scale using {@link MoneyConstants#DEFAULT_ROUNDING}. Does not check
     * precision — use {@link #requireValid(BigDecimal)} for full validation.
     */
    public static BigDecimal normalize(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount is required");
        return amount.setScale(MoneyConstants.SCALE, MoneyConstants.DEFAULT_ROUNDING);
    }

    /**
     * Returns {@code true} when the amount has at most {@link MoneyConstants#SCALE} fractional
     * digits (no rounding required to store as {@code numeric(..., 4)}).
     */
    public static boolean hasValidScale(BigDecimal amount) {
        if (amount == null) {
            return false;
        }
        try {
            amount.setScale(MoneyConstants.SCALE, RoundingMode.UNNECESSARY);
            return true;
        } catch (ArithmeticException ex) {
            return false;
        }
    }

    /**
     * Returns {@code true} when the amount fits PostgreSQL {@code numeric(19, 4)} at money scale
     * without dropping fractional precision (scale must already be valid).
     */
    public static boolean fitsNumeric19_4(BigDecimal amount) {
        if (amount == null) {
            return false;
        }
        if (!hasValidScale(amount)) {
            return false;
        }
        BigDecimal fixed = amount.setScale(MoneyConstants.SCALE, RoundingMode.UNNECESSARY);
        return fixed.precision() <= MoneyConstants.PRECISION;
    }

    /**
     * Ensures the amount fits {@code numeric(19, 4)}.
     *
     * @throws IllegalArgumentException if scale exceeds 4 or precision exceeds 19
     */
    public static void requireFitsNumeric19_4(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount is required");
        if (!hasValidScale(amount)) {
            throw new IllegalArgumentException(
                    "money amount must have at most " + MoneyConstants.SCALE + " decimal places");
        }
        BigDecimal fixed = amount.setScale(MoneyConstants.SCALE, RoundingMode.UNNECESSARY);
        if (fixed.precision() > MoneyConstants.PRECISION) {
            throw new IllegalArgumentException(
                    "money amount exceeds numeric("
                            + MoneyConstants.PRECISION
                            + ", "
                            + MoneyConstants.SCALE
                            + ") precision");
        }
    }

    /**
     * Parses a decimal string into a validated non-negative money amount.
     *
     * @throws IllegalArgumentException if blank, not a number, or fails money rules
     */
    public static BigDecimal parse(String raw) {
        return parse(raw, false);
    }

    /**
     * Parses a decimal string into a validated money amount.
     */
    public static BigDecimal parse(String raw, boolean allowNegative) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("money amount is required");
        }
        String trimmed = raw.trim();
        // Reject scientific notation and non-decimal noise for API money strings.
        if (trimmed.indexOf('e') >= 0 || trimmed.indexOf('E') >= 0) {
            throw new IllegalArgumentException("money amount must not use scientific notation");
        }
        final BigDecimal parsed;
        try {
            parsed = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("money amount must be a valid decimal number", ex);
        }
        return requireValid(parsed, allowNegative);
    }

    /**
     * Canonical zero at money scale.
     */
    public static BigDecimal zero() {
        return MoneyConstants.ZERO;
    }

    /**
     * Compares two amounts after money-scale normalization (nulls not allowed).
     */
    public static int compare(BigDecimal left, BigDecimal right) {
        return normalize(left).compareTo(normalize(right));
    }

    /**
     * Returns {@code true} when the two amounts are equal at money scale.
     */
    public static boolean amountsEqual(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return left == right;
        }
        return compare(left, right) == 0;
    }

    /**
     * Adds two money amounts with money-scale normalization of the result. Operands must already
     * be valid money values (use {@link #requireValid} first when accepting client input).
     */
    public static BigDecimal add(BigDecimal left, BigDecimal right) {
        Objects.requireNonNull(left, "left is required");
        Objects.requireNonNull(right, "right is required");
        return normalize(left.add(right));
    }

    /**
     * Subtracts {@code right} from {@code left} with money-scale normalization.
     */
    public static BigDecimal subtract(BigDecimal left, BigDecimal right) {
        Objects.requireNonNull(left, "left is required");
        Objects.requireNonNull(right, "right is required");
        return normalize(left.subtract(right));
    }

    /**
     * Multiplies a money amount by a non-money factor (e.g. quantity) and normalizes to money
     * scale. Does not accept {@code double} factors — use {@link BigDecimal}.
     */
    public static BigDecimal multiply(BigDecimal amount, BigDecimal factor) {
        Objects.requireNonNull(amount, "amount is required");
        Objects.requireNonNull(factor, "factor is required");
        return normalize(amount.multiply(factor));
    }

    /**
     * Rejects floating-point money sources. Prefer constructing {@link BigDecimal} from strings or
     * integers.
     *
     * @throws UnsupportedOperationException always — doubles are not allowed for money
     */
    public static BigDecimal fromDouble(double ignored) {
        throw new UnsupportedOperationException(
                "Do not use double/float for money; use BigDecimal or a decimal string");
    }

    /**
     * Rejects floating-point money sources.
     *
     * @throws UnsupportedOperationException always
     */
    public static BigDecimal fromFloat(float ignored) {
        throw new UnsupportedOperationException(
                "Do not use double/float for money; use BigDecimal or a decimal string");
    }
}
