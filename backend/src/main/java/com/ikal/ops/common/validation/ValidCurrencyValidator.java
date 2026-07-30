package com.ikal.ops.common.validation;

import com.ikal.ops.common.money.Currencies;
import com.ikal.ops.common.money.CurrencyCodes;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Jakarta Bean Validation implementation of {@link ValidCurrency} (SKB §18.1, §34.4).
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 *
 * @see Currencies
 * @see CurrencyCodes
 */
public class ValidCurrencyValidator implements ConstraintValidator<ValidCurrency, CharSequence> {

    private boolean sarOnly;
    private boolean sarFirstSupportedOnly;

    @Override
    public void initialize(ValidCurrency annotation) {
        this.sarOnly = annotation.sarOnly();
        this.sarFirstSupportedOnly = annotation.sarFirstSupportedOnly();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        String raw = value.toString();
        if (raw.isBlank()) {
            // Blank handled by @NotBlank when required; optional blank is not a valid code.
            return false;
        }
        if (!Currencies.isValidIso(raw)) {
            return false;
        }
        if (sarOnly) {
            return CurrencyCodes.isSar(raw);
        }
        if (sarFirstSupportedOnly) {
            return Currencies.isSarFirstSupported(raw);
        }
        return true;
    }
}
