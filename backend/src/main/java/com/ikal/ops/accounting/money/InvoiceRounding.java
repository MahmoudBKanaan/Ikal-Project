package com.ikal.ops.accounting.money;

import com.ikal.ops.common.money.MoneyConstants;
import com.ikal.ops.common.money.MoneyValues;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Single rounding policy for invoice snapshots, XML, and PDF.
 *
 * <p>Stored amounts use {@code numeric(19,4)}. Human/XML presentation uses 2 decimal places
 * (SAR fils) with HALF_UP. Do not round in controllers or renderers.
 */
public final class InvoiceRounding {
    public static final int PRESENTATION_SCALE = 2;
    public static final RoundingMode MODE = RoundingMode.HALF_UP;

    private InvoiceRounding() {
    }

    public static BigDecimal store(BigDecimal amount) {
        return MoneyValues.normalize(amount);
    }

    public static BigDecimal present(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount is required");
        return amount.setScale(PRESENTATION_SCALE, MODE);
    }

    public static String presentString(BigDecimal amount) {
        return present(amount).toPlainString();
    }

    public static BigDecimal tax(BigDecimal taxable, BigDecimal rate) {
        Objects.requireNonNull(taxable, "taxable is required");
        Objects.requireNonNull(rate, "rate is required");
        return store(taxable.multiply(rate).setScale(MoneyConstants.SCALE, MODE));
    }

    public static boolean presentationEquals(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return left == right;
        }
        return present(left).compareTo(present(right)) == 0;
    }
}
