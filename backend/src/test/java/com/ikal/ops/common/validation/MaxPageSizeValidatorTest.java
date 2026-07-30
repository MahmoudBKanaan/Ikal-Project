package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.PageSizeEnforcer;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link MaxPageSize} / {@link MaxPageSizeValidator}.
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 */
@Tag("unit")
class MaxPageSizeValidatorTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsNullAndWithinLimit() {
        assertThat(validator.validate(new SampleRequest(null))).isEmpty();
        assertThat(validator.validate(new SampleRequest(1))).isEmpty();
        assertThat(validator.validate(new SampleRequest(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE)))
                .isEmpty();
        assertThat(validator.validate(new SampleRequest(20))).isEmpty();
    }

    @Test
    void rejectsOversizeAndNonPositive() {
        Set<ConstraintViolation<SampleRequest>> over =
                validator.validate(new SampleRequest(PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE + 1));
        assertThat(over).isNotEmpty();
        assertThat(over.iterator().next().getMessage()).contains("maximum page size");

        assertThat(validator.validate(new SampleRequest(0))).isNotEmpty();
        assertThat(validator.validate(new SampleRequest(-5))).isNotEmpty();
    }

    @Test
    void respectsCustomMaxValue() {
        assertThat(validator.validate(new StrictRequest(25))).isEmpty();
        assertThat(validator.validate(new StrictRequest(26))).isNotEmpty();
    }

    @Test
    void initialize_rejectsInvalidAnnotationValue() {
        MaxPageSizeValidator v = new MaxPageSizeValidator();
        assertThatThrownBy(() -> v.initialize(annotationWithValue(0)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static MaxPageSize annotationWithValue(int value) {
        return new MaxPageSize() {
            @Override
            public String message() {
                return "{validation.max_page_size}";
            }

            @Override
            public Class<?>[] groups() {
                return new Class<?>[0];
            }

            @Override
            @SuppressWarnings("unchecked")
            public Class<? extends jakarta.validation.Payload>[] payload() {
                return (Class<? extends jakarta.validation.Payload>[]) new Class<?>[0];
            }

            @Override
            public int value() {
                return value;
            }

            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return MaxPageSize.class;
            }
        };
    }

    private record SampleRequest(@MaxPageSize Integer size) {
    }

    private record StrictRequest(@MaxPageSize(25) Integer size) {
    }
}
