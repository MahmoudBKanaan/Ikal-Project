package com.ikal.ops.common.validation;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.CONSTRUCTOR;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.TYPE_USE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import com.ikal.ops.common.api.PageSizeEnforcer;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Bean Validation constraint: page {@code size} / {@code limit} must not exceed the maximum (SKB
 * §9.5).
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 *
 * <p>Apply on {@link Integer} / {@code int} request fields that represent page size or result
 * limit. {@code null} is valid (pair with {@code @NotNull} when required; {@link
 * com.ikal.ops.common.api.PaginationRequest} applies defaults before construction).
 *
 * <p>Default maximum is {@link PageSizeEnforcer#DEFAULT_MAX_PAGE_SIZE}. Override with {@link
 * #value()} when an endpoint needs a stricter cap.
 *
 * @see MaxPageSizeValidator
 * @see PageSizeEnforcer
 */
@Documented
@Constraint(validatedBy = MaxPageSizeValidator.class)
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE})
@Retention(RUNTIME)
public @interface MaxPageSize {

    String message() default "{validation.max_page_size}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * Maximum allowed page size (inclusive). Defaults to {@link
     * PageSizeEnforcer#DEFAULT_MAX_PAGE_SIZE}.
     */
    int value() default PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE;
}
