package com.ikal.ops.common.validation;

import com.ikal.ops.common.money.MoneyValues;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.math.BigDecimal;

/**
 * Jakarta Bean Validation implementation of {@link ValidMoney} (SKB §34.4).
 *
 * <p><strong>Add money value validation utilities.</strong>
 *
 * @see MoneyValues
 */
public class ValidMoneyValidator implements ConstraintValidator<ValidMoney, BigDecimal> {

    private boolean allowNegative;

    @Override
    public void initialize(ValidMoney annotation) {
        this.allowNegative = annotation.allowNegative();
    }

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return MoneyValues.isValid(value, allowNegative);
    }
}
