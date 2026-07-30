package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.CreateBrandRequest;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.security.dto.CreateUserRequest;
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
 * Unit tests for {@link NoControlCharacters} on request DTOs (SKB §8.7).
 *
 * <p><strong>Add validation against control characters in request text fields where
 * appropriate.</strong>
 */
@Tag("unit")
class NoControlCharactersValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (factory != null) {
            factory.close();
        }
    }

    @Test
    void acceptsValidBrandNamesIncludingArabic() {
        CreateBrandRequest request = new CreateBrandRequest(
                UUID.randomUUID(),
                "CheesyPal",
                "تشيزي بال",
                "CHEESYPAL",
                BrandType.RESTAURANT,
                null,
                "Casual meals",
                "وجبات سريعة",
                null);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsControlCharactersInBrandNameEn() {
        CreateBrandRequest request = new CreateBrandRequest(
                UUID.randomUUID(),
                "Bad\nName",
                "اسم",
                "CODE",
                BrandType.RESTAURANT,
                null,
                null,
                null,
                null);

        Set<ConstraintViolation<CreateBrandRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations)
                .anyMatch(v -> v.getPropertyPath().toString().equals("nameEn")
                        && v.getMessage().toLowerCase().contains("control"));
    }

    @Test
    void rejectsNullByteInCompanyName() {
        UpdateCompanyRequest request = new UpdateCompanyRequest(
                "Ikal\u0000",
                "إكال",
                "Asia/Riyadh",
                "SAR");

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void rejectsCrLfInUserDisplayName() {
        CreateUserRequest request = new CreateUserRequest(
                UUID.randomUUID(),
                "user@example.com",
                "Display\r\nName",
                null,
                com.ikal.ops.security.domain.UserType.INTERNAL,
                com.ikal.ops.security.domain.LoginProvider.GOOGLE,
                "subj-1",
                true);

        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);

        assertThat(violations)
                .anyMatch(v -> v.getPropertyPath().toString().equals("displayName"));
    }

    @Test
    void nullOptionalFieldsPassControlCharacterCheck() {
        CreateBrandRequest request = new CreateBrandRequest(
                UUID.randomUUID(),
                "Luqma",
                "لقمة",
                "LUQMA",
                BrandType.CLOUD,
                null,
                null,
                null,
                null);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void validatorRejectsTabByDefault() {
        NoControlCharactersValidator unit = new NoControlCharactersValidator();
        NoControlCharacters annotation = sampleAnnotation(false, false);
        unit.initialize(annotation);

        assertThat(unit.isValid("a\tb", null)).isFalse();
        assertThat(unit.isValid("ok text", null)).isTrue();
        assertThat(unit.isValid(null, null)).isTrue();
    }

    @Test
    void validatorAllowsNewlinesWhenConfigured() {
        NoControlCharactersValidator unit = new NoControlCharactersValidator();
        unit.initialize(sampleAnnotation(true, false));

        assertThat(unit.isValid("line1\nline2", null)).isTrue();
        assertThat(unit.isValid("a\u0000b", null)).isFalse();
    }

    private static NoControlCharacters sampleAnnotation(boolean allowNewlines, boolean allowTabs) {
        return new NoControlCharacters() {
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return NoControlCharacters.class;
            }

            @Override
            public String message() {
                return "{validation.no_control_characters}";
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
            public boolean allowNewlines() {
                return allowNewlines;
            }

            @Override
            public boolean allowTabs() {
                return allowTabs;
            }
        };
    }
}
