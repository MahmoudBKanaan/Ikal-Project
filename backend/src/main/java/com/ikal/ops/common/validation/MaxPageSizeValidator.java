package com.ikal.ops.common.validation;

import com.ikal.ops.common.api.PageSizeEnforcer;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Jakarta Bean Validation implementation of {@link MaxPageSize} (SKB §9.5).
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 *
 * @see PageSizeEnforcer
 */
public class MaxPageSizeValidator implements ConstraintValidator<MaxPageSize, Number> {

    private int max;

    @Override
    public void initialize(MaxPageSize annotation) {
        this.max = annotation.value();
        if (max < PageSizeEnforcer.MIN_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "@MaxPageSize value must be >= " + PageSizeEnforcer.MIN_PAGE_SIZE);
        }
    }

    @Override
    public boolean isValid(Number value, ConstraintValidatorContext context) {
        // Null: optional field / default applied elsewhere (PaginationRequest.of).
        if (value == null) {
            return true;
        }
        int size = value.intValue();
        // Reject non-positive and over-max. Positive lower bound is part of page-size rules.
        if (size < PageSizeEnforcer.MIN_PAGE_SIZE) {
            return false;
        }
        return size <= max;
    }
}
