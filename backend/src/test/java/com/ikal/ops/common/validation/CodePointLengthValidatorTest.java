package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.CreateBrandRequest;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link CodePointLength} Bean Validation constraint (SKB §8.7).
 *
 * <p><strong>Add reusable Unicode code-point length validator.</strong>
 */
@Tag("unit")
class CodePointLengthValidatorTest {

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

    @Test
    void acceptsBrandNamesWithinCodePointLimit() {
        CreateBrandRequest request = new CreateBrandRequest(
                UUID.randomUUID(),
                "SHabab",
                "شباب",
                "SHABAB",
                BrandType.RESTAURANT,
                null,
                null,
                null,
                null);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsBrandNameExceedingMaxCodePoints() {
        String tooLong = "ا".repeat(256);
        CreateBrandRequest request = new CreateBrandRequest(
                UUID.randomUUID(),
                tooLong,
                "شباب",
                "SHABAB",
                BrandType.RESTAURANT,
                null,
                null,
                null,
                null);

        Set<ConstraintViolation<CreateBrandRequest>> violations = validator.validate(request);

        assertThat(violations)
                .anyMatch(v -> v.getPropertyPath().toString().equals("nameEn"));
    }

    @Test
    void countsEmojiAsSingleCodePointTowardMax() {
        // max 255 code points; 254 letters + 1 emoji = 255 code points, more UTF-16 units
        String value = "a".repeat(254) + "😀";
        assertThat(UnicodeCodePointLength.of(value)).isEqualTo(255);
        assertThat(value.length()).isGreaterThan(255);

        CreateBrandRequest request = new CreateBrandRequest(
                UUID.randomUUID(),
                value,
                "اسم",
                "CODE1",
                BrandType.CLOUD,
                null,
                null,
                null,
                null);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsCurrencyNotExactlyThreeCodePoints() {
        assertThat(validator.validate(new UpdateCompanyRequest("Ikal", "إكال", "Asia/Riyadh", "SA")))
                .anyMatch(v -> v.getPropertyPath().toString().equals("defaultCurrency"));
        assertThat(validator.validate(new UpdateCompanyRequest("Ikal", "إكال", "Asia/Riyadh", "SAR")))
                .isEmpty();
    }

    @Test
    void nullIsValidForConstraint() {
        CodePointLengthValidator unit = new CodePointLengthValidator();
        unit.initialize(annotation(1, 10));
        assertThat(unit.isValid(null, null)).isTrue();
    }

    @Test
    void directValidatorEnforcesMinAndMax() {
        CodePointLengthValidator unit = new CodePointLengthValidator();
        unit.initialize(annotation(2, 4));

        assertThat(unit.isValid("a", null)).isFalse();
        assertThat(unit.isValid("ab", null)).isTrue();
        assertThat(unit.isValid("abcd", null)).isTrue();
        assertThat(unit.isValid("abcde", null)).isFalse();
        assertThat(unit.isValid("إك", null)).isTrue();
        assertThat(unit.isValid("إكال", null)).isTrue();
        assertThat(unit.isValid("إكالة", null)).isFalse();
    }

    private static CodePointLength annotation(int min, int max) {
        return new CodePointLength() {
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return CodePointLength.class;
            }

            @Override
            public String message() {
                return "{validation.code_point_length}";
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
            public int min() {
                return min;
            }

            @Override
            public int max() {
                return max;
            }
        };
    }
}
