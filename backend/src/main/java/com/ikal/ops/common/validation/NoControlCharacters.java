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
 * Rejects control characters in request text fields (SKB §8.7).
 *
 * <p><strong>Add validation against control characters in request text fields where
 * appropriate.</strong>
 *
 * <p>Null values are considered valid (combine with {@code @NotNull} / {@code @NotBlank} when the
 * field is required). Arabic and other printable Unicode text is allowed.
 *
 * <p>Use on free-text API request fields (names, descriptions, display names, notes). Prefer
 * {@code allowNewlines = true} only for intentionally multiline body fields.
 */
@Documented
@Constraint(validatedBy = NoControlCharactersValidator.class)
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
@Repeatable(NoControlCharacters.List.class)
public @interface NoControlCharacters {

    String message() default "{validation.no_control_characters}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * When {@code true}, {@code \\n} and {@code \\r} are allowed (multiline text fields).
     */
    boolean allowNewlines() default false;

    /**
     * When {@code true}, {@code \\t} is allowed.
     */
    boolean allowTabs() default false;

    @Documented
    @Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
    @Retention(RUNTIME)
    @interface List {
        NoControlCharacters[] value();
    }
}
