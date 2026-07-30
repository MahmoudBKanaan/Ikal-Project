package com.ikal.ops.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Jakarta Bean Validation adapter for {@link ArabicSafeText} using
 * {@link ArabicSafeStringUtils}.
 */
public class ArabicSafeTextValidator implements ConstraintValidator<ArabicSafeText, CharSequence> {

    private int maxCodePoints;

    @Override
    public void initialize(ArabicSafeText annotation) {
        this.maxCodePoints = annotation.maxCodePoints();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int max = maxCodePoints > 0 ? maxCodePoints : -1;
        return ArabicSafeStringUtils.isValidArabicSafePlainText(value, max);
    }
}
