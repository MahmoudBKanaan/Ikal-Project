package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Bean Validation tests for {@link ArabicSafeText} (Arabic-safe utilities adapter).
 */
@Tag("unit")
class ArabicSafeTextValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.close();
        }
    }

    static class SampleRequest {
        @ArabicSafeText(maxCodePoints = 20)
        String name;

        SampleRequest(String name) {
            this.name = name;
        }
    }

    @Test
    void acceptsArabicAndEnglishWithinLimit() {
        assertThat(validator.validate(new SampleRequest("شباب SHabab"))).isEmpty();
        assertThat(validator.validate(new SampleRequest("إكال"))).isEmpty();
    }

    @Test
    void rejectsControlCharactersAndMarkupAndTooLong() {
        Set<ConstraintViolation<SampleRequest>> controls =
                validator.validate(new SampleRequest("bad\nname"));
        Set<ConstraintViolation<SampleRequest>> markup =
                validator.validate(new SampleRequest("<script>x</script>"));
        Set<ConstraintViolation<SampleRequest>> tooLong =
                validator.validate(new SampleRequest("أ".repeat(25)));

        assertThat(controls).isNotEmpty();
        assertThat(markup).isNotEmpty();
        assertThat(tooLong).isNotEmpty();
    }

    @Test
    void nullFieldPassesConstraint() {
        assertThat(validator.validate(new SampleRequest(null))).isEmpty();
    }

    @Test
    void directValidatorUsesUtilities() {
        ArabicSafeTextValidator unit = new ArabicSafeTextValidator();
        unit.initialize(new ArabicSafeText() {
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return ArabicSafeText.class;
            }

            @Override
            public String message() {
                return "{validation.arabic_safe_text}";
            }

            @Override
            public Class<?>[] groups() {
                return new Class<?>[0];
            }

            @Override
            public Class<? extends jakarta.validation.Payload>[] payload() {
                return new Class[0];
            }

            @Override
            public int maxCodePoints() {
                return 10;
            }
        });

        assertThat(unit.isValid("مرحبا", null)).isTrue();
        assertThat(unit.isValid("x".repeat(11), null)).isFalse();
        assertThat(unit.isValid(null, null)).isTrue();
    }
}
