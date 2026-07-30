package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.api.FieldErrorDetail;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.validation.FieldError;

/**
 * Unit tests for localized validation error text (SKB §8.4 / §15.4).
 *
 * <p><strong>Add localized validation error responses.</strong>
 */
@Tag("unit")
class ValidationErrorLocalizerTest {

    private ValidationErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.validation.failed", Locale.ENGLISH, "Validation failed.");
        source.addMessage("error.validation.failed", Locale.forLanguageTag("ar"), "فشل التحقق من صحة البيانات.");
        source.addMessage(MessageCatalog.VALIDATION_REQUIRED, Locale.ENGLISH, "must not be blank");
        source.addMessage(MessageCatalog.VALIDATION_REQUIRED, Locale.forLanguageTag("ar"), "يجب ألا يكون فارغاً");
        source.addMessage(MessageCatalog.VALIDATION_EMAIL, Locale.ENGLISH, "must be a valid email address");
        source.addMessage(
                MessageCatalog.VALIDATION_EMAIL, Locale.forLanguageTag("ar"), "يجب أن يكون بريداً إلكترونياً صالحاً");
        source.addMessage("validation.no_control_characters", Locale.ENGLISH, "must not contain control characters");
        source.addMessage(
                "validation.no_control_characters",
                Locale.forLanguageTag("ar"),
                "يجب ألا يحتوي على أحرف تحكم");
        source.addMessage(MessageCatalog.ERROR_FIELD_INVALID, Locale.ENGLISH, "This field is invalid.");
        source.addMessage(MessageCatalog.ERROR_FIELD_INVALID, Locale.forLanguageTag("ar"), "هذا الحقل غير صالح.");
        localizer = new ValidationErrorLocalizer(new MessageService(source));
    }

    @Test
    void topLevelValidationMessageIsLocalized() {
        assertThat(localizer.validationFailedMessage(Locale.ENGLISH)).isEqualTo("Validation failed.");
        assertThat(localizer.validationFailedMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("فشل التحقق من صحة البيانات.");
        assertThat(localizer.validationFailedMessageAr()).isEqualTo("فشل التحقق من صحة البيانات.");
        assertThat(ErrorCodes.VALIDATION_FAILED).isEqualTo("validation.failed");
    }

    @Test
    void fieldErrorNotBlankIsLocalizedForArabic() {
        FieldError fieldError = new FieldError("request", "name", null, false, new String[] {"NotBlank"}, null, null);
        FieldErrorDetail detail = localizer.localizeFieldError(fieldError, Locale.forLanguageTag("ar"));

        assertThat(detail.field()).isEqualTo("name");
        assertThat(detail.code()).isEqualTo("NotBlank");
        assertThat(detail.message()).isEqualTo("يجب ألا يكون فارغاً");
    }

    @Test
    void fieldErrorEmailIsLocalizedForEnglish() {
        FieldError fieldError = new FieldError("request", "email", "x", false, new String[] {"Email"}, null, "bad");
        FieldErrorDetail detail = localizer.localizeFieldError(fieldError, Locale.ENGLISH);

        assertThat(detail.message()).isEqualTo("must be a valid email address");
        assertThat(detail.hasRejectedValue()).isTrue();
    }

    @Test
    void constraintViolationUsesMappedCode() {
        FieldErrorDetail detail = localizer.localizeConstraintViolation(
                "create.nameAr", "NoControlCharacters", null, Locale.forLanguageTag("ar"));

        assertThat(detail.field()).isEqualTo("create.nameAr");
        assertThat(detail.code()).isEqualTo("NoControlCharacters");
        assertThat(detail.message()).isEqualTo("يجب ألا يحتوي على أحرف تحكم");
    }

    @Test
    void fallsBackToDefaultMessageWhenNoMapping() {
        FieldErrorDetail detail = localizer.localizeConstraintViolation(
                "x", "CustomConstraint", "custom default", Locale.ENGLISH);

        assertThat(detail.message()).isEqualTo("custom default");
    }

    @Test
    void fallsBackToEnglishWhenArabicMappingMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(MessageCatalog.VALIDATION_REQUIRED, Locale.ENGLISH, "must not be blank");
        ValidationErrorLocalizer englishOnly = new ValidationErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.resolveFieldMessage("NotBlank", null, Locale.forLanguageTag("ar")))
                .isEqualTo("must not be blank");
    }
}
