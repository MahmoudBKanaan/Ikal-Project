package com.ikal.ops.common.validation;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.CONSTRUCTOR;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.TYPE_USE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Bean Validation constraint for money {@link java.math.BigDecimal} amounts (SKB §34.4).
 *
 * <p><strong>Add money value validation utilities.</strong>
 *
 * <p>Validates that the value fits {@code numeric(19, 4)} with at most 4 decimal places. By default
 * amounts must be non-negative. Set {@link #allowNegative()} for adjustments / journal lines.
 *
 * <p>{@code null} is valid (pair with {@code @NotNull} when required).
 *
 * @see ValidMoneyValidator
 * @see com.ikal.ops.common.money.MoneyValues
 */
@Documented
@Constraint(validatedBy = ValidMoneyValidator.class)
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
public @interface ValidMoney {

    String message() default "{validation.money.invalid}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * When {@code true}, negative amounts are allowed.
     */
    boolean allowNegative() default false;
}
