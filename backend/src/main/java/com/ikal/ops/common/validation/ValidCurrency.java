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
 * Bean Validation constraint for ISO 4217 currency codes with SAR-first options (SKB §18.1, §34.4).
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 *
 * <p>{@code null} is valid (pair with {@code @NotNull}/{@code @NotBlank} when required). Non-blank
 * values must be valid ISO 4217 alphabetic codes (case-insensitive). Use {@link #sarOnly()} for
 * endpoints that only accept {@code SAR}. Use {@link #sarFirstSupportedOnly()} for MVP SAR-first
 * supported set (currently SAR only).
 *
 * @see ValidCurrencyValidator
 * @see com.ikal.ops.common.money.Currencies
 */
@Documented
@Constraint(validatedBy = ValidCurrencyValidator.class)
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
public @interface ValidCurrency {

    String message() default "{validation.currency}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * When {@code true}, only {@code SAR} is accepted.
     */
    boolean sarOnly() default false;

    /**
     * When {@code true}, only currencies in the SAR-first supported set are accepted (MVP: SAR).
     * Ignored when {@link #sarOnly()} is {@code true}.
     */
    boolean sarFirstSupportedOnly() default false;
}
