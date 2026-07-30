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
 * Arabic-safe plain-text constraint for request fields (SKB §8.7).
 *
 * <p>Built on {@link ArabicSafeStringUtils}: allows Arabic and English, counts max length in code
 * points, rejects control characters and dangerous markup.
 *
 * <p>Null is valid (combine with {@code @NotNull}/{@code @NotBlank} when required).
 */
@Documented
@Constraint(validatedBy = ArabicSafeTextValidator.class)
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
@Repeatable(ArabicSafeText.List.class)
public @interface ArabicSafeText {

    String message() default "{validation.arabic_safe_text}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * Maximum length in Unicode code points (not bytes). Use {@code 0} or negative to disable.
     */
    int maxCodePoints() default 255;

    @Documented
    @Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
    @Retention(RUNTIME)
    @interface List {
        ArabicSafeText[] value();
    }
}
