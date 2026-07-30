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
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Validates string length by Unicode code points (SKB §8.7), not bytes or UTF-16 units.
 *
 * <p><strong>Add reusable Unicode code-point length validator.</strong>
 *
 * <p>Reusable across request DTOs. Null is considered valid (pair with {@code @NotNull} /
 * {@code @NotBlank} when required). Empty string has length {@code 0}.
 *
 * <p>Example: {@code @CodePointLength(min = 1, max = 255)} on a bilingual name field.
 *
 * @see UnicodeCodePointLength
 */
@Documented
@Constraint(validatedBy = CodePointLengthValidator.class)
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
@Repeatable(CodePointLength.List.class)
public @interface CodePointLength {

    String message() default "{validation.code_point_length}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * Minimum number of Unicode code points (inclusive). Default {@code 0}.
     */
    int min() default 0;

    /**
     * Maximum number of Unicode code points (inclusive). Default {@link Integer#MAX_VALUE}.
     */
    int max() default Integer.MAX_VALUE;

    @Documented
    @Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
    @Retention(RUNTIME)
    @interface List {
        CodePointLength[] value();
    }
}
