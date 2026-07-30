package com.ikal.ops.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Jakarta Bean Validation implementation of {@link CodePointLength} (SKB §8.7).
 *
 * <p><strong>Add reusable Unicode code-point length validator.</strong>
 *
 * @see UnicodeCodePointLength
 */
public class CodePointLengthValidator implements ConstraintValidator<CodePointLength, CharSequence> {

    private int min;
    private int max;

    @Override
    public void initialize(CodePointLength annotation) {
        this.min = annotation.min();
        this.max = annotation.max();
        if (min < 0) {
            throw new IllegalArgumentException("@CodePointLength min must be >= 0");
        }
        if (max < 0) {
            throw new IllegalArgumentException("@CodePointLength max must be >= 0");
        }
        if (min > max) {
            throw new IllegalArgumentException("@CodePointLength min must be <= max");
        }
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        // Null handled by @NotNull / @NotBlank when required.
        if (value == null) {
            return true;
        }
        return UnicodeCodePointLength.isBetween(value, min, max);
    }
}
